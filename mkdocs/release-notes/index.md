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

### VCFA 9 authentication can use vIDM for upgraded environments

Build Tools now supports VCFA 9 environments upgraded from Aria Automation 8.x that continue to use vIDM as their identity provider. Set `vcfa.auth.provider` to `VIDM` to select the Aria Automation CSP authentication flow; the default `VCFA` value preserves the existing Cloud Director session flow. In vIDM mode, the configured `vcfa.refresh.token` is used when present.

#### Previous Behavior

Authentication was selected from the product version alone. Every VCFA 9 environment used Cloud Director session endpoints, so users authenticated through vIDM could not authenticate successfully.

#### New Behavior

VCFA 9 authentication can be explicitly selected as `VCFA` or `VIDM`. The vIDM option uses CSP authentication with either username and password or a refresh token.

#### Relevant Documentation

- [Issue 1293](https://github.com/vmware/build-tools-for-vmware-aria/issues/1293)

## Upgrade procedure

[//]: # (Explain in details if something needs to be done)
