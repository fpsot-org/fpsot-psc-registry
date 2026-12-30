// SPDX-License-Identifier: Apache-2.0

package main

import (
	"os"
	"strings"
	"testing"
)

func check(t *testing.T, path string) Result {
	t.Helper()
	f, err := os.Open(path)
	if err != nil {
		t.Fatal(err)
	}
	defer f.Close()
	res, err := Check(f)
	if err != nil {
		t.Fatal(err)
	}
	return res
}

func TestAGoodBomPasses(t *testing.T) {
	res := check(t, "testdata/pass.xml")
	if !res.OK() {
		t.Fatalf("expected PASS, got %v", res.Problems)
	}
	if got := res.Imports[0]; got != "io.quarkus.platform:quarkus-bom:3.40.2.1" {
		t.Errorf("the import was read as %s", got)
	}
	if len(res.Managed) != len(Siblings) {
		t.Errorf("expected %d managed modules, got %v", len(Siblings), res.Managed)
	}
}

func TestABadBomFailsForEachReason(t *testing.T) {
	res := check(t, "testdata/fail.xml")
	if res.OK() {
		t.Fatal("expected FAIL")
	}
	all := strings.Join(res.Problems, "\n")
	for _, want := range []string{
		"quarkus-bom must come first",
		"io.quarkus:quarkus-core:3.40.2: the BOM must not manage a Quarkus artifact",
		"fpsot-psc-registry-client is missing",
		"fpsot-psc-registry-rules is at 1.1.0",
	} {
		if !strings.Contains(all, want) {
			t.Errorf("no problem says %q in:\n%s", want, all)
		}
	}
}

func TestABomWithoutTheCoreFails(t *testing.T) {
	res, err := Check(strings.NewReader(`<project><version>1.0.0</version></project>`))
	if err != nil {
		t.Fatal(err)
	}
	if res.OK() || !strings.Contains(strings.Join(res.Problems, "\n"), "does not import quarkus-bom") {
		t.Fatalf("expected a missing quarkus-bom, got %v", res.Problems)
	}
}

func TestTheRepositoryBomPasses(t *testing.T) {
	path := "../../bom/target/.flattened-pom.xml"
	if _, err := os.Stat(path); err != nil {
		t.Skip("the BOM is not flattened yet; run the Maven build of bom first")
	}
	if res := check(t, path); !res.OK() {
		t.Fatalf("the BOM of the repository fails: %v", res.Problems)
	}
}
