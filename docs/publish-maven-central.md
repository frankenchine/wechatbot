# Publish to Maven Central

This repository is already organized as a multi-module Maven project and includes plugin management entries needed for Central release.

## 1) Prerequisites

- Sonatype Central account
- GPG keypair available locally
- `settings.xml` with server credentials (for Sonatype)

## 2) Configure `settings.xml`

Add:

- `<server>` entry for Sonatype
- optional `<profile>` for `gpg.executable`, `gpg.passphrase`

## 3) Switch to release version

Update all modules from `0.1.0-SNAPSHOT` to a release version, for example:

- `0.1.0`

## 4) Run release build

```bash
mvn clean deploy -P release -DskipTests=false
```

## 5) Close and release staging repository

Use Sonatype portal/workflow to close and release artifacts.

## 6) Post-release

- bump to next snapshot (`0.1.1-SNAPSHOT`)
- update changelog and tags

## Notes

- `wechatbot-bom` is the recommended import for downstream applications.
- `wechatbot-spring-boot-starter` is the main integration artifact for Spring Boot projects.
