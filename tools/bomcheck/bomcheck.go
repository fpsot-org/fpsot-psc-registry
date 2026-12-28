// SPDX-License-Identifier: Apache-2.0

// Command bomcheck checks the flattened bill of materials of the registry capability (CAP-300, CAP-301).
//
// Usage:
//
//	bomcheck bom/target/.flattened-pom.xml
//
// The BOM passes when it imports quarkus-bom first, manages no other io.quarkus artifact, and manages every
// published module of the capability at the version of the BOM. The command prints what it found and exits with
// 0 when the BOM passes, 1 when it fails, and 2 when it cannot read the file.
package main

import (
	"encoding/xml"
	"fmt"
	"io"
	"os"
	"regexp"
	"strings"
)

// Group is the group id of the modules of the capability.
const Group = "org.fpsot.psc.registry"

// Siblings are the published modules that the BOM must manage; -app, -parent and the test capability are not
// published.
var Siblings = []string{
	"fpsot-psc-registry-model",
	"fpsot-psc-registry-rules",
	"fpsot-psc-registry-api",
	"fpsot-psc-registry-runtime",
	"fpsot-psc-registry-deployment",
	"fpsot-psc-registry-client",
}

type pom struct {
	GroupID    string     `xml:"groupId"`
	ArtifactID string     `xml:"artifactId"`
	Version    string     `xml:"version"`
	Properties properties `xml:"properties"`
	Managed    []managed  `xml:"dependencyManagement>dependencies>dependency"`
}

type managed struct {
	GroupID    string `xml:"groupId"`
	ArtifactID string `xml:"artifactId"`
	Version    string `xml:"version"`
	Type       string `xml:"type"`
	Scope      string `xml:"scope"`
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

var placeholder = regexp.MustCompile(`\$\{([^}]+)\}`)

// Result is what the check found.
type Result struct {
	Version  string
	Imports  []string
	Managed  []string
	Problems []string
}

// OK tells whether the BOM passes.
func (r Result) OK() bool {
	return len(r.Problems) == 0
}

// Check reads a flattened BOM and checks it.
func Check(r io.Reader) (Result, error) {
	var p pom
	if err := xml.NewDecoder(r).Decode(&p); err != nil {
		return Result{}, fmt.Errorf("cannot read the BOM: %w", err)
	}
	props := map[string]string{}
	for k, v := range p.Properties {
		props[k] = v
	}
	props["project.version"] = p.Version
	props["project.groupId"] = p.GroupID
	props["project.artifactId"] = p.ArtifactID
	resolve := func(s string) string {
		for i := 0; i < 10 && strings.Contains(s, "${"); i++ {
			s = placeholder.ReplaceAllStringFunc(s, func(m string) string {
				if v, ok := props[m[2:len(m)-1]]; ok {
					return v
				}
				return m
			})
		}
		return strings.TrimSpace(s)
	}

	res := Result{Version: p.Version}
	found := map[string]string{}
	sawCore := false
	for i, d := range p.Managed {
		g, a, v := resolve(d.GroupID), resolve(d.ArtifactID), resolve(d.Version)
		coords := g + ":" + a + ":" + v
		isImport := resolve(d.Scope) == "import" && resolve(d.Type) == "pom"
		isCore := isImport && a == "quarkus-bom" && (g == "io.quarkus" || g == "io.quarkus.platform")
		switch {
		case isCore:
			sawCore = true
			res.Imports = append(res.Imports, coords)
			if i != 0 {
				res.Problems = append(res.Problems, fmt.Sprintf("%s is entry %d; quarkus-bom must come first (CAP-300)", coords, i+1))
			}
		case isImport:
			res.Imports = append(res.Imports, coords)
			if strings.HasPrefix(g, "io.quarkus") {
				res.Problems = append(res.Problems, fmt.Sprintf("%s: the BOM imports a Quarkus BOM other than quarkus-bom", coords))
			}
		default:
			res.Managed = append(res.Managed, coords)
			if strings.HasPrefix(g, "io.quarkus") {
				res.Problems = append(res.Problems, fmt.Sprintf("%s: the BOM must not manage a Quarkus artifact (CAP-300)", coords))
			}
			if g == Group {
				found[a] = v
			}
		}
	}
	if !sawCore {
		res.Problems = append(res.Problems, "the BOM does not import quarkus-bom (CAP-300)")
	}
	for _, s := range Siblings {
		v, ok := found[s]
		switch {
		case !ok:
			res.Problems = append(res.Problems, fmt.Sprintf("%s:%s is missing (CAP-301)", Group, s))
		case v != p.Version:
			res.Problems = append(res.Problems, fmt.Sprintf("%s:%s is at %s, not at the version of the BOM %s (CAP-301)", Group, s, v, p.Version))
		}
	}
	return res, nil
}

func main() {
	if len(os.Args) != 2 {
		fmt.Fprintln(os.Stderr, "usage: bomcheck <flattened BOM>")
		os.Exit(2)
	}
	f, err := os.Open(os.Args[1])
	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(2)
	}
	defer f.Close()
	res, err := Check(f)
	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(2)
	}
	fmt.Printf("BOM version %s\n", res.Version)
	for _, i := range res.Imports {
		fmt.Printf("  import  %s\n", i)
	}
	for _, m := range res.Managed {
		fmt.Printf("  manages %s\n", m)
	}
	if res.OK() {
		fmt.Println("PASS")
		return
	}
	for _, p := range res.Problems {
		fmt.Printf("  problem %s\n", p)
	}
	fmt.Println("FAIL")
	os.Exit(1)
}
