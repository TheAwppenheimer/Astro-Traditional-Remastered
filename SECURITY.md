# Security and signing

Release APKs are signed with a maintainer-controlled key. The private signing key and its password are intentionally excluded from this repository. Never publish keystore files, signing passwords, or GitHub authentication tokens.

Builds made with a different key are separate app signatures and cannot update an installation signed by the maintainer key. Keep your own key backed up and private if you build and distribute a personal variant.
