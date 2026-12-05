# Tasks

## 1. Guard the OpenAPI filter wiring

- [x] 1.1 Extend `OpenApiDocumentTest` with an assertion that the OAuth2 security scheme in `/openapi?format=json` has a token URL ending in `/protocol/openid-connect/token` (design D4). Verify it passes against the current, unmoved code with `mvn test -Dtest=OpenApiDocumentTest`.

## 2. Move the packages (mechanical commit)

- [x] 2.1 `git mv` every directory under `src/main/java/com/gepardec/mega/hexagon/` and `src/test/java/com/gepardec/mega/hexagon/` (including `HexagonalArchitectureTest.java` and `ResourceParameterNamesTest.java`) one level up to `com/gepardec/mega/`, then remove the empty `hexagon` directories. Verify `find src -type d -name hexagon -path '*java*'` returns nothing.
- [x] 2.2 Replace `com.gepardec.mega.hexagon.` with `com.gepardec.mega.` and `"com.gepardec.mega.hexagon"` with `"com.gepardec.mega"` in all `.java` files, in the OpenAPI generator `apiPackage` / `modelPackage` in `pom.xml` and in the `mp.openapi.filter` value in `src/main/resources/application.yaml` (design D1). Verify with `grep -rn 'mega\.hexagon' src/main src/test pom.xml` returning nothing.
- [x] 2.3 Rewrite the ArchUnit package patterns in `HexagonalArchitectureTest`: `"..hexagon..<layer>.."` becomes `"com.gepardec.mega..<layer>.."` and `"..hexagon.."` becomes `"com.gepardec.mega.."` (design D3). Verify that `grep -n 'hexagon' src/test/java/com/gepardec/mega/HexagonalArchitectureTest.java` shows only the class name and prose, and that `mvn test -Dtest=HexagonalArchitectureTest,ResourceParameterNamesTest` passes.
- [x] 2.4 Run `mvn clean package` and verify that compilation, the regenerated OpenAPI sources under `target/generated-sources` (now `com/gepardec/mega/generated`) and the full test suite (including `OpenApiDocumentTest` from 1.1) succeed.
- [x] 2.5 Commit the move on its own: only renames, the package replacement, the pom/YAML values and the ArchUnit patterns. Verify with `git show --stat` that the files under `openspec/` and `AGENTS.md` are not in it.

## 3. Agent instructions

- [x] 3.1 Rewrite the "New Hexagonal Backend" section and the "All code lives in the hexagon" line in `AGENTS.md` (design D6): describe the code under `com.gepardec.mega` organised in topics, apply the `clean-ddd-hexagonal` skill to all application code, and drop the "new backend beside legacy code" framing. Keep the structure bullets and the architectural rules, with package wording updated. Verify that `grep -n 'hexagon' AGENTS.md` returns only the skill name and the architectural-style wording.

## 4. Spec Purpose lines

- [x] 4.1 Edit the Purpose sections that deltas cannot change (design D5). In `openspec/specs/hexagon-layer-constraints/spec.md`, replace `com.gepardec.mega.hexagon` with a reference to the application code. In `openspec/specs/hexagon-boundary-conventions/spec.md`, drop "and isolation from legacy compatibility concerns". Verify `grep -n 'com.gepardec\|legacy' openspec/specs/hexagon-layer-constraints/spec.md openspec/specs/hexagon-boundary-conventions/spec.md` returns no Purpose-line hits.

## 5. Final checks

- [x] 5.1 Verify no stray package references remain: `grep -rn hexagon src/main/java src/test/java src/main/resources pom.xml --exclude-dir=db` returns only `HexagonalArchitectureTest` (class name and prose), and `src/main/resources/db/changelog/hexagon/` and `changelog-master.xml` are unchanged (`git diff 99d9bb98 --stat -- src/main/resources/db` is empty; 99d9bb98 is the branch head before this change) (design D2).
- [x] 5.2 Run the full code hygiene check `mvn package -Prewrite-check`. If it reports drift, fix it with `mvn rewrite:run` and re-run the check until the build passes.
