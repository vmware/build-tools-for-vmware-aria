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

[//]: # (### *Feature Name*)
[//]: # (Describe the feature)
[//]: # (Optional But higlhy recommended Specify *NONE* if missing)
[//]: # (#### Relevant Documentation:)

[//]: # (Improvements -> Bugfixes/hotfixes or general improvements)

## Improvements

### vROps policy parent IDs are normalized during push

When a vROps policy package is pushed to a target environment, Build Tools now normalizes parent-policy IDs in the policy XML before import. Policies exported from a source environment may contain a `Default Policy` ID that differs from the target environment; the fix matches the parent policy by name and replaces the source ID with the target policy ID.

#### Previous Behavior

Policies created under `Default Policy` could fail to import because the exported XML referenced the source environment's parent-policy ID.

#### New Behavior

Policy ZIP archives are inspected during push. Matching parent-policy names are resolved against the target vROps server, and mismatched parent-policy IDs are rewritten in the XML before the archive is uploaded.

#### Relevant Documentation:

- [Issue 898](https://github.com/vmware/build-tools-for-vmware-aria/issues/898)

## Upgrade procedure

[//]: # (Explain in details if something needs to be done)
