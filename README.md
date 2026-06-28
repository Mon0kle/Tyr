# Tyr

**Tyr** is an Android application built to assist security auditors during mobile
security assessments. It reproduces a set of common malware techniques inside a
single, controlled toolbox so that auditors can quickly evaluate whether a target
application is vulnerable to them — and demonstrate the impact to stakeholders.

Beyond attack simulations, Tyr bundles a few automation helpers (such as
deploying `frida-server`) to streamline repetitive tasks during an audit.

## Context

Modern Android malware relies on a handful of recurring techniques to steal data:
abusing the Accessibility API, drawing overlays on top of legitimate apps,
capturing the screen, instrumenting processes at runtime, and reading process
memory. Tyr packages these techniques as guided, self-contained "tests" so an
auditor can run them against a target app and observe whether the app detects or
resists the attack.

---

## Features

| Module | What it does | Root required |
|--------|--------------|:---:|
| **Accessibility** | Uses an Android Accessibility Service to monitor and log a target app's UI events (text, view IDs, all views). Demonstrates how much an app with accessibility permissions can read. Logs can be exported as a ZIP. | No* |
| **Overlay** | Launches a floating overlay bubble (via the *Draw over other apps* permission) to simulate a tapjacking / overlay attack and check whether the target app blocks it. | No |
| **Screenshot** | Starts a foreground media-projection service that can silently capture the screen of any app from a notification action. Tests resistance to screen-capture attacks. | No |
| **Frida** | Automates downloading a selected `frida-server` release and deploying/starting it on the device for dynamic instrumentation. | Yes |
| **Memory Dump** | Selects a running process and dumps its readable memory regions to files for offline analysis. | Yes |

\* On rooted devices the accessibility service can be enabled automatically; otherwise the user is sent to system settings to enable it manually.

---

## Requirements

- **Android 10** or higher.
- For the **Frida** and **Memory Dump** modules: a **rooted** device.
- Some modules ask for runtime permissions on first use:
  - Accessibility service access
  - "Draw over other apps" (overlay)
  - Screen capture (media projection)
  - Notifications

---

## Installation

Download the latest **APK** from the
[Releases](https://github.com/Mon0kle/Tyr/releases) page and install it on your device.

You may need to enable **"Install unknown apps"** for your browser or file
manager in Android settings.

---

## Disclaimer

Tyr is a security research and auditing tool. The authors are not responsible for
any misuse. Use it only against systems you own or have explicit written
authorization to test.
