# MC Projection Printer（网页控投影打印机 MOD）

Minecraft 1.12.2 Forge 客户端 MOD：把 `.schematic` / `.litematic` 蓝图以"投影"方式叠加进世界，并由内置打印机自动寻路、自动放置方块完成建造；全程可通过浏览器网页控制台远程操控，支持同机多开集群协同合建。

> ⚠️ 使用前必读 [DISCLAIMER.md](DISCLAIMER.md)。本项目含反作弊对抗研究代码，仅仅供学习与个人单机研究。

## 功能

- **3D 投影**：读取 Schematica / Litematica 蓝图，半透明叠加渲染，保留 WorldEdit 原点坐标，不强制 move-to-player。
- **自动建造打印机**：贪心盒压缩 + 跨层楼梯寻路（A*，stepHeight 1.25）+ 涉水自动上浮 + 防自困三级脱困 + 自愈看门狗；农业流水线（先补水→锄湿耕地→同层绑定立刻播种）。
- **网页控制台（默认 `127.0.0.1:18766`，多开自动递增到 18785）**：`/status`、`/action`（load / load_at / unload / print 开关等）、`/logs` 实时日志、2D 画布实时投影与队友位置。
- **同机多号集群总控**：`/cluster`、`/cluster_action`；一个网页总控同机所有在线实例；多号合建同一投影（自动扇区分条 + 跨区支援 + 工种分工 + 互斥锁防砌死队友 + 共享补充箱索引），或多号各建不同投影。
- **人机验证熔断**：仅在标题含"请选择/完成验证/任意物品/人机/验证"的 GUI 弹出时 0ms 熔断停打印，非验证 GUI 不误报。
- **被动 trace（CaptchaTrace）**：记录聊天 / title / 箱子 GUI 全量快照 / 坐标心跳到本地 jsonl，供离线协议分析（默认关闭写入敏感内容，见配置）。

## 安全默认（开源版改动）

- 网页控制台**默认只绑 `127.0.0.1`**。如需局域网/跨机访问，显式加 JVM 参数 `-Dmcproj.web.bind=0.0.0.0`，并**强烈建议**同时设 `-Dmcproj.web.token=<随机串>`；设 token 后所有变更类端点（`/action`、`/cluster_action`、`/upload`）必须带 `?token=` 或 `X-Auth-Token` 头，否则 403。
- 数据/蓝图/日志目录不再硬编码系统公共路径，改为可配置：优先 `-Dmcproj.home=<dir>`，其次环境变量 `MCPROJ_HOME`，默认 `~/.mc_projection`。
- 源码已做轻度标识符混淆与敏感字符串编码（见 `build/` 说明），公开 API、注解、Web 端点、配置 key 保持不变。

## 配置项

| 参数 | 默认 | 说明 |
| --- | --- | --- |
| `-Dmcproj.home` | `~/.mc_projection` | 蓝图 / 日志 / 配置根目录 |
| `-Dmcproj.web.bind` | `127.0.0.1` | 网页控制台绑定地址 |
| `-Dmcproj.web.token` | 空 | 变更端点鉴权 token |
| 游戏内配置 `printer.placeDelay` | 见 cfg | 放置间隔 tick |
| 游戏内配置 `printer.placeDistance` | 见 cfg | 放置距离 |

## 编译与安装

见 [BUILD.md](BUILD.md)。概述：用你自己合法拥有的 MC 1.12.2 客户端生成 SRG 底 jar，配合 Forge 14.23.5.2768 与 Guava，`javac --release 8` 编译 `src/`，按 `build/MANIFEST.MF` 打包成 jar 放入 `mods/`。

## 目录

```
src/      MOD 源码（net.optifine.util.*）
build/    编译/重映射辅助脚本 + MANIFEST + 混淆映射（映射表不建议公开）
README.md / DISCLAIMER.md / BUILD.md
```

## 许可

源码部分见仓库 LICENSE（建议 MIT 用于自研代码）；引用的 Schematica / LunatriusCore 上游许可各自保留；**不包含**任何 Mojang / Forge 二进制。