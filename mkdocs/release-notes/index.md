[//]: # (VERSION_PLACEHOLDER DO NOT DELETE)
[//]: # (Used when working on a new release.)
[//]: # (Nothing here is optional. If a step must not be performed, it must be said so)
[//]: # (Do not fill the version, it will be done automatically)
[//]: # (Quick Intro to what is the focus of this release)

## Breaking Changes

[//]: # (### *Breaking Change*)
[//]: # (Describe the breaking change AND explain how to resolve it)
[//]: # (You can utilize internal links /e.g. link to the upgrade procedure, link to the improvement|deprecation that introduced this/)

## Deprecations

[//]: # (### *Deprecation*)
[//]: # (Explain what is deprecated and suggest alternatives)

[//]: # (Features -> New Functionality)

## Features

### *Configurable TypeScript runtime targets for Rhino*

The TypeScript transpiler now supports selecting the target Orchestrator runtime through `--target` / `-t`, or through the Maven property `vrotsc.target`.

This allows projects to preserve the legacy ES5/Rhino 1.7 output while opting into native ES2015+ behavior for VCF 9.1 and newer Rhino engines. ES5 remains the default for backward compatibility.

Supported targets include `es5`, `rhino1.8`, `rhino1.9`, `es2015` through `es2023`, and `esnext`. Modern Rhino targets emit native syntax and APIs without replacing supported array, object, string, `Map`, `Set`, and spread operations with `VROES.Shims` transformations.

For example:

```shell
vrotsc src --target rhino1.8
```

Or in Maven:

```xml
<vrotsc.target>rhino1.9</vrotsc.target>
```

#### Relevant Documentation:

- NONE

[//]: # (Improvements -> Bugfixes/hotfixes or general improvements)

## Improvements

[//]: # (### *Improvement Name* )
[//]: # (Talk ONLY regarding the improvement)
[//]: # (Optional But higlhy recommended)
[//]: # (#### Previous Behavior)
[//]: # (Explain how it used to behave, regarding to the change)
[//]: # (Optional But higlhy recommended)
[//]: # (#### New Behavior)
[//]: # (Explain how it behaves now, regarding to the change)
[//]: # (Optional But higlhy recommended Specify *NONE* if missing)
[//]: # (#### Relevant Documentation:)

## Upgrade procedure

No upgrade action is required. Existing projects continue to use ES5/Rhino 1.7 compatibility unless they explicitly configure `--target` or `vrotsc.target`.