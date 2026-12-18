<h1 align="center">HBM NTM Reforged</h1>

<p align="center">
  <a href="README.md">English</a> /
  <a href="README_ru.md">Русский</a> /
  <a href="README_zh.md">简体中文</a> /
  <a href="README_kr.md">한국어</a> /
  <a href="README_ua.md">Українська</a>
</p>

<p align="center">
  <a href="https://discord.gg/BgrqdWEK">
    <img src="https://img.shields.io/discord/901451468282941470?color=5865f2&label=Discord&style=flat&logo=discord&logoColor=white" alt="Discord">
  </a>
  <a href="https://modrinth.com/mod/hbm-ntm-reforged">
    <img src="https://img.shields.io/badge/Modrinth-HBM%20NTM%20Reforged-00AF5C?style=flat&logo=modrinth&logoColor=white" alt="Modrinth">
  </a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/hbm-ntm-reforged">
    <img src="https://img.shields.io/badge/CurseForge-HBM%20NTM%20Reforged-f16436?style=flat&logo=curseforge&logoColor=white" alt="CurseForge">
  </a>
</p>

HBM NTM Reforged is a Minecraft Forge 1.12.2 port of the original HBM's Nuclear Tech Mod.

The main idea behind this project is simple: bring the original mod to 1.12.2 and combine it with content from Extended Edition, so players get the best possible experience in one place. I wanted the things I liked from Extended Edition, the things I missed from the original mod, and space content as well, all in a single mod instead of juggling separate forks and editions.

That is what Reforged is aiming for. I am also working on my own additions on top of that, things I personally want to see in the mod that are not in the other versions.

## Discord

Join the Discord community for bug reports, suggestions, development updates, modded Minecraft discussion, and future public server plans.

[Join the Discord](https://discord.gg/BgrqdWEK)

## Dependencies

### Required

- [MixinBooter](https://modrinth.com/mod/mixinbooter) - required library for Minecraft 1.12.2 mod compatibility.
- [ConnectedTexturesMod / CTM](https://www.curseforge.com/minecraft/mc-mods/ctm/files/2915363) - required for connected texture/model support.

## Test builds (for players)

Every push to `main` and every pull request runs a **Test Build** on GitHub Actions and uploads a playable jar.

1. Open [Actions](https://github.com/alexsander55455455-cmyk/HBM-NTM-Reforged/actions/workflows/build-test.yml)
2. Pick a successful run (green check)
3. Scroll to **Artifacts** → download `HBM-NTM-Reforged-testbuild-…`
4. Unzip → put the `.jar` in your `mods` folder (and remove older HBM Reforged jars)

Artifacts expire after **15 days**. For a stable public release, use CurseForge / Modrinth instead.

You can also start a build manually: **Actions → Test Build → Run workflow**.

## Bug reports

Found a crash, broken recipe, or visual bug?

[Open a GitHub Issue](https://github.com/alexsander55455455-cmyk/HBM-NTM-Reforged/issues/new?template=bug_report.yml)

Please include your mod version, Forge version, steps to reproduce, and `latest.log` or crash report if possible. For crashes on a fresh fix, say whether you used a **test build from Actions** or a release jar.

## CurseForge

https://www.curseforge.com/minecraft/mc-mods/hbm-ntm-reforged

## Credits

This project was inspired by the work of the HBM NTM community and the people behind these mods. Thank you to everyone who built, maintained, and contributed to them.

### Main foundation

- [HBM's Nuclear Tech Mod](https://www.curseforge.com/minecraft/mc-mods/hbms-nuclear-tech-mod) - the original mod and the core basis of Reforged

### Also inspired by

- [HBM's Nuclear Tech Mod Extended Edition](https://www.curseforge.com/minecraft/mc-mods/hbms-nuclear-tech-mod-extended-edition)
- [HBM Nuclear Tech Mod Community Edition](https://www.curseforge.com/minecraft/mc-mods/hbm-nuclear-tech-mod-community-edition)
- [HBM's NTM CE Space](https://www.curseforge.com/minecraft/mc-mods/hbms-ntm-ce-space)

Original HBM's Nuclear Tech Mod belongs to its original creators.

## License

This project follows the GNU Lesser General Public License v3.0 where applicable.

See `LICENSE` and `LICENSE.LESSER` for details.

## Support the project

If you enjoy HBM NTM Reforged and would like to support its continued development, donations are completely voluntary. The mod remains free for everyone.

- **TON (TON network):** `UQCHMdMEJc88vxPWLdBX0jG4ITzDLGiq2Nj3XDtYP9WZOdro`
- **USDT (TRON network, TRC-20):** `TL1uLznGLfAkzNCxUCxE8Axxh3wyZmKWRD`

Thank you for supporting the project!
