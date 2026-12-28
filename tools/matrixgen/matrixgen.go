// SPDX-License-Identifier: Apache-2.0

// Command matrixgen writes the module matrix of the registry capability from the POM properties (CAP-603, CAP-800,
// CAP-904).
//
// Usage:
//
//	matrixgen [-root DIR] [-format md|adoc] [-lang en|fr] [-replace FILE] [-check]
//
// It reads the modules of the root POM, its profiles included, and the properties fpsot.native.since,
// fpsot.native and maven.deploy.skip of each module POM. The status comes from metadata.status of the extension
// descriptor of the runtime module, and the Quarkus stream from quarkus.platform.version of the root POM.
//
// The format md prints the README matrix of the published modules. The format adoc prints the support matrix of
// every module, with a dash as the status of a module that is not published. With -replace, the table replaces the
// lines between the markers "matrixgen:begin" and "matrixgen:end" of FILE. With -check, the file is left as it is and
// the command exits with 1 when its table is stale. Exit codes: 0 on success, 1 on a stale table, 2 on a usage or
// read error.
package main

import (
	"bufio"
	"bytes"
	"encoding/xml"
	"errors"
	"flag"
	"fmt"
	"io"
	"os"
	"path/filepath"
	"regexp"
	"strings"
)

// Module is one row of the matrix.
type Module struct {
	Kind        string
	Artifact    string
	NativeSince string
	Published   bool
}

// Reactor is what the POMs say.
type Reactor struct {
	Stream  string
	Status  string
	Modules []Module
}

type pom struct {
	ArtifactID string     `xml:"artifactId"`
	Properties properties `xml:"properties"`
	Modules    []string   `xml:"modules>module"`
	Profiles   []struct {
		Modules []string `xml:"modules>module"`
	} `xml:"profiles>profile"`
}

type properties map[string]string

// UnmarshalXML reads the free-form elements of <properties> into a map.
func (p *properties) UnmarshalXML(d *xml.Decoder, start xml.StartElement) error {
	m := properties{}
	for {
		tok, err := d.Token()
		if err != nil {
			return err
		}
		switch t := tok.(type) {
		case xml.StartElement:
			var value string
			if err := d.DecodeElement(&value, &t); err != nil {
				return err
			}
			m[t.Name.Local] = strings.TrimSpace(value)
		case xml.EndElement:
			*p = m
			return nil
		}
	}
}

var (
	kind     = regexp.MustCompile(`^fpsot-psc-[a-z][a-z0-9]*-(.+)$`)
	stream   = regexp.MustCompile(`^(\d+\.\d+)\.`)
	statusRe = regexp.MustCompile(`^\s+status:\s*(\S+)\s*$`)
)

func readPom(path string) (pom, error) {
	var p pom
	b, err := os.ReadFile(path)
	if err != nil {
		return p, err
	}
	if err := xml.Unmarshal(b, &p); err != nil {
		return p, fmt.Errorf("%s: %w", path, err)
	}
	return p, nil
}

func readStatus(root string) (string, error) {
	f, err := os.Open(filepath.Join(root, "runtime", "src", "main", "resources", "META-INF", "quarkus-extension.yaml"))
	if err != nil {
		return "", err
	}
	defer f.Close()
	s := bufio.NewScanner(f)
	for s.Scan() {
		if m := statusRe.FindStringSubmatch(s.Text()); m != nil {
			return m[1], nil
		}
	}
	if err := s.Err(); err != nil {
		return "", err
	}
	return "", errors.New("the extension descriptor of the runtime module has no metadata.status")
}

// Read reads the reactor under root.
func Read(root string) (Reactor, error) {
	var r Reactor
	parent, err := readPom(filepath.Join(root, "pom.xml"))
	if err != nil {
		return r, err
	}
	m := stream.FindStringSubmatch(parent.Properties["quarkus.platform.version"])
	if m == nil {
		return r, errors.New("the root POM has no quarkus.platform.version of the form <major>.<minor>.<patch>")
	}
	r.Stream = m[1]
	if r.Status, err = readStatus(root); err != nil {
		return r, err
	}
	folders := append([]string{}, parent.Modules...)
	for _, p := range parent.Profiles {
		folders = append(folders, p.Modules...)
	}
	for _, folder := range folders {
		p, err := readPom(filepath.Join(root, filepath.FromSlash(strings.TrimSpace(folder)), "pom.xml"))
		if err != nil {
			return r, err
		}
		m := Module{
			Artifact:    p.ArtifactID,
			NativeSince: p.Properties["fpsot.native.since"],
			Published:   p.Properties["maven.deploy.skip"] != "true",
		}
		if k := kind.FindStringSubmatch(p.ArtifactID); k != nil {
			m.Kind = k[1]
		}
		r.Modules = append(r.Modules, m)
	}
	return r, nil
}

var labels = map[string]map[string]string{
	"en": {"kind": "Kind", "artifact": "Artifact", "status": "Status", "since": "Native since", "jvm": "JVM only",
		"published": "Published", "stream": "Quarkus stream", "yes": "Yes", "no": "No"},
	"fr": {"kind": "Genre", "artifact": "Artefact", "status": "État", "since": "Natif depuis", "jvm": "JVM seulement",
		"published": "Publié", "stream": "Flux Quarkus", "yes": "Oui", "no": "Non"},
}

func native(m Module, l map[string]string) string {
	if m.NativeSince != "" {
		return m.NativeSince
	}
	return l["jvm"]
}

// Markdown returns the README matrix of the published modules.
func Markdown(r Reactor, lang string) string {
	l := labels[lang]
	var b strings.Builder
	fmt.Fprintf(&b, "| %s | %s | %s | %s |\n|---|---|---|---|\n", l["kind"], l["artifact"], l["status"], l["since"])
	for _, m := range r.Modules {
		if m.Published {
			fmt.Fprintf(&b, "| %s | `%s` | %s | %s |\n", m.Kind, m.Artifact, r.Status, native(m, l))
		}
	}
	return b.String()
}

// AsciiDoc returns the support matrix of every module.
func AsciiDoc(r Reactor, lang string) string {
	l := labels[lang]
	var b strings.Builder
	b.WriteString("[cols=\"1,3,1,1,1,1\",options=\"header\"]\n|===\n")
	fmt.Fprintf(&b, "|%s |%s |%s |%s |%s |%s\n", l["kind"], l["artifact"], l["published"], l["status"], l["since"], l["stream"])
	for _, m := range r.Modules {
		published, status := l["no"], "-"
		if m.Published {
			published, status = l["yes"], r.Status
		}
		fmt.Fprintf(&b, "\n|%s |`%s` |%s |%s |%s |%s\n", m.Kind, m.Artifact, published, status, native(m, l), r.Stream)
	}
	b.WriteString("|===\n")
	return b.String()
}

// Replace puts table between the markers of the file at path. It returns whether the file changed, or would change
// when check is true.
func Replace(path, table string, check bool) (bool, error) {
	b, err := os.ReadFile(path)
	if err != nil {
		return false, err
	}
	lines := strings.SplitAfter(string(b), "\n")
	begin, end := -1, -1
	for i, line := range lines {
		switch {
		case strings.Contains(line, "matrixgen:begin") && begin < 0:
			begin = i
		case strings.Contains(line, "matrixgen:end") && begin >= 0:
			end = i
		}
		if end >= 0 {
			break
		}
	}
	if begin < 0 || end < 0 {
		return false, fmt.Errorf("%s: no matrixgen:begin and matrixgen:end markers", path)
	}
	var out bytes.Buffer
	for _, line := range lines[:begin+1] {
		out.WriteString(line)
	}
	out.WriteString(table)
	for _, line := range lines[end:] {
		out.WriteString(line)
	}
	if bytes.Equal(out.Bytes(), b) {
		return false, nil
	}
	if check {
		return true, nil
	}
	return true, os.WriteFile(path, out.Bytes(), 0o644)
}

func run(args []string, stdout, stderr io.Writer) int {
	fs := flag.NewFlagSet("matrixgen", flag.ContinueOnError)
	fs.SetOutput(stderr)
	root := fs.String("root", ".", "the repository root")
	format := fs.String("format", "md", "md for the README matrix, adoc for the support matrix")
	lang := fs.String("lang", "en", "en or fr")
	file := fs.String("replace", "", "the file whose table to replace")
	check := fs.Bool("check", false, "with -replace, fail on a stale table instead of writing")
	if err := fs.Parse(args); err != nil {
		return 2
	}
	if _, ok := labels[*lang]; !ok || (*format != "md" && *format != "adoc") || fs.NArg() != 0 {
		fmt.Fprintln(stderr, "usage: matrixgen [-root DIR] [-format md|adoc] [-lang en|fr] [-replace FILE] [-check]")
		return 2
	}
	r, err := Read(*root)
	if err != nil {
		fmt.Fprintf(stderr, "matrixgen: %v\n", err)
		return 2
	}
	table := Markdown(r, *lang)
	if *format == "adoc" {
		table = AsciiDoc(r, *lang)
	}
	if *file == "" {
		fmt.Fprint(stdout, table)
		return 0
	}
	changed, err := Replace(*file, table, *check)
	if err != nil {
		fmt.Fprintf(stderr, "matrixgen: %v\n", err)
		return 2
	}
	switch {
	case changed && *check:
		fmt.Fprintf(stdout, "FAIL %s: the module matrix differs from the POM properties; run matrixgen\n", *file)
		return 1
	case changed:
		fmt.Fprintf(stdout, "updated %s\n", *file)
	default:
		fmt.Fprintf(stdout, "ok %s\n", *file)
	}
	return 0
}

func main() { os.Exit(run(os.Args[1:], os.Stdout, os.Stderr)) }
