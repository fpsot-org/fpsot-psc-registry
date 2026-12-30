// SPDX-License-Identifier: Apache-2.0

package main

import (
	"bytes"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestReadFindsEveryModuleWithItsProperties(t *testing.T) {
	r, err := Read("testdata/reactor")
	if err != nil {
		t.Fatal(err)
	}
	if r.Stream != "3.40" {
		t.Errorf("the stream was read as %q", r.Stream)
	}
	if r.Status != "experimental" {
		t.Errorf("the status was read as %q", r.Status)
	}
	want := []Module{
		{Kind: "runtime", Artifact: "fpsot-psc-example-runtime", NativeSince: "0.1.0", Published: true},
		{Kind: "bom", Artifact: "fpsot-psc-example-bom", Published: true},
		{Kind: "app", Artifact: "fpsot-psc-example-app", NativeSince: "0.2.0"},
		{Kind: "docs", Artifact: "fpsot-psc-example-docs"},
	}
	if len(r.Modules) != len(want) {
		t.Fatalf("expected %d modules, got %+v", len(want), r.Modules)
	}
	for i, m := range want {
		if r.Modules[i] != m {
			t.Errorf("module %d: expected %+v, got %+v", i, m, r.Modules[i])
		}
	}
}

func TestMarkdownListsThePublishedModulesOnly(t *testing.T) {
	r, err := Read("testdata/reactor")
	if err != nil {
		t.Fatal(err)
	}
	got := Markdown(r, "en")
	want := "| Kind | Artifact | Status | Native since |\n" +
		"|---|---|---|---|\n" +
		"| runtime | `fpsot-psc-example-runtime` | experimental | 0.1.0 |\n" +
		"| bom | `fpsot-psc-example-bom` | experimental | JVM only |\n"
	if got != want {
		t.Errorf("got\n%s\nwant\n%s", got, want)
	}
	if fr := Markdown(r, "fr"); !strings.Contains(fr, "| Genre | Artefact | État | Natif depuis |") ||
		!strings.Contains(fr, "| JVM seulement |") {
		t.Errorf("the French table is\n%s", fr)
	}
}

func TestAsciiDocListsEveryModule(t *testing.T) {
	r, err := Read("testdata/reactor")
	if err != nil {
		t.Fatal(err)
	}
	got := AsciiDoc(r, "en")
	for _, s := range []string{"|`fpsot-psc-example-docs` |No |- |JVM only |3.40", "|`fpsot-psc-example-runtime` |Yes |", "|3.40"} {
		if !strings.Contains(got, s) {
			t.Errorf("the table lacks %q:\n%s", s, got)
		}
	}
}

func TestReplaceKeepsTheTextAroundTheMarkers(t *testing.T) {
	path := filepath.Join(t.TempDir(), "README.md")
	before := "intro\n<!-- matrixgen:begin -->\nold\n<!-- matrixgen:end -->\noutro\n"
	if err := os.WriteFile(path, []byte(before), 0o644); err != nil {
		t.Fatal(err)
	}
	changed, err := Replace(path, "| new |\n", false)
	if err != nil || !changed {
		t.Fatalf("changed %v, err %v", changed, err)
	}
	b, _ := os.ReadFile(path)
	want := "intro\n<!-- matrixgen:begin -->\n| new |\n<!-- matrixgen:end -->\noutro\n"
	if string(b) != want {
		t.Errorf("got\n%s", b)
	}
	if changed, err := Replace(path, "| new |\n", true); err != nil || changed {
		t.Errorf("a second run reports a change: %v, %v", changed, err)
	}
	if changed, _ := Replace(path, "| other |\n", true); !changed {
		t.Error("the check missed a stale table")
	}
}

func TestReplaceFailsWithoutMarkers(t *testing.T) {
	path := filepath.Join(t.TempDir(), "page.adoc")
	if err := os.WriteFile(path, []byte("no markers\n"), 0o644); err != nil {
		t.Fatal(err)
	}
	if _, err := Replace(path, "x\n", false); err == nil {
		t.Error("expected an error")
	}
}

func TestReadFailsWithoutTheQuarkusVersion(t *testing.T) {
	root := t.TempDir()
	pom := `<project xmlns="http://maven.apache.org/POM/4.0.0"><artifactId>x</artifactId></project>`
	if err := os.WriteFile(filepath.Join(root, "pom.xml"), []byte(pom), 0o644); err != nil {
		t.Fatal(err)
	}
	if _, err := Read(root); err == nil || !strings.Contains(err.Error(), "quarkus.platform.version") {
		t.Errorf("expected an error that names quarkus.platform.version, got %v", err)
	}
}

func TestRunExitCodes(t *testing.T) {
	path := filepath.Join(t.TempDir(), "README.md")
	stale := "<!-- matrixgen:begin -->\n| old |\n<!-- matrixgen:end -->\n"
	if err := os.WriteFile(path, []byte(stale), 0o644); err != nil {
		t.Fatal(err)
	}
	var out, errOut bytes.Buffer
	if code := run([]string{"-root", "testdata/reactor", "-replace", path, "-check"}, &out, &errOut); code != 1 {
		t.Errorf("a stale table gave exit code %d, output %q", code, out.String())
	}
	if code := run([]string{"-root", "testdata/reactor", "-replace", path}, &out, &errOut); code != 0 {
		t.Errorf("a write gave exit code %d: %s", code, errOut.String())
	}
	if code := run([]string{"-root", "testdata/reactor", "-replace", path, "-check"}, &out, &errOut); code != 0 {
		t.Errorf("a fresh table gave exit code %d", code)
	}
	for _, args := range [][]string{{"-format", "pdf"}, {"-lang", "de"}, {"extra"}, {"-nosuchflag"}} {
		if code := run(args, &out, &errOut); code != 2 {
			t.Errorf("usage %v gave exit code %d", args, code)
		}
	}
	if code := run([]string{"-root", t.TempDir()}, &out, &errOut); code != 2 {
		t.Errorf("an unreadable reactor gave exit code %d", code)
	}
}
