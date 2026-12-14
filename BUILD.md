# 编译 / BUILD

本仓库**只含源码与构建脚本**，不含任何 Mojang / Forge 二进制。你需要自备合法拥有的 Minecraft 1.12.2 客户端与 Forge installer 产物。

## 0. 依赖准备（自备，不分发）

- JDK 17（用 `--release 8` 交叉编译到 Java 8 字节码）。
- Forge 1.12.2 **14.23.5.2768** universal jar（含 `deobfuscation_data-1.12.2.lzma`）。从 Forge 官方 installer 离线安装后在 `libraries/net/minecraftforge/forge/1.12.2-14.23.5.2768/` 取得。
- 你自己的 1.12.2 客户端 jar：`.minecraft/versions/1.12.2/1.12.2.jar`。
- Guava 21.0、log4j-api 2.0-beta9、LWJGL 2.9.4（均在 Forge 安装后的 `libraries/` 下）。
- ASM（asm / asm-commons / asm-tree / asm-util，9.x）+ 一个 LZMA 解码实现（`LZMA.LzmaInputStream`，可用七进制 SDK 或自行替换为 apache commons-compress 的 LZMA）。
- 上游 MOD universal jar：LunatriusCore 1.2.0.42、Schematica 1.8.0.169（各自许可保留）。

## 1. 生成 SRG 编译底 jar

`BuildSrgMcJar` 读取 forge universal 内的 deobf lzma 映射，把 forge + 客户端 jar 合并重映射成 SRG 命名、并公开访问修饰符的编译 classpath jar：

```
javac -cp asm.jar;asm-commons.jar;asm-tree.jar;asm-util.jar;lzma.jar -d build/classes build/BuildSrgMcJar.java
java -cp build/classes;asm.jar;asm-commons.jar;asm-tree.jar;asm-util.jar;lzma.jar BuildSrgMcJar ^
     <forge-1.12.2-14.23.5.2768.jar> <1.12.2.jar> build/mc-srg-1.12.2.jar
```

## 2. 重映射上游 MOD 到隐身命名空间

```
javac -cp asm.jar;asm-commons.jar -d build/classes build/RemapProjectionJars.java
java -cp build/classes;asm.jar;asm-commons.jar RemapProjectionJars build/remapped-classes ^
     <LunatriusCore-1.12.2-1.2.0.42-universal.jar> <Schematica-1.12.2-1.8.0.169-universal.jar>
```

产出 `build/remapped-classes/net/optifine/util/{core,render}/...`，作为编译 classpath 目录。

## 3. 编译本 MOD 源码

```
javac --release 8 -encoding UTF-8 -nowarn ^
  -cp build/mc-srg-1.12.2.jar;<forge-universal.jar>;guava-21.0.jar;log4j-api-2.0-beta9.jar;lwjgl-2.9.4.jar;build/remapped-classes;<mclans-ioup.jar 若编译 AntiCheatBridge> ^
  -d build/classes-mod (Get-ChildItem src -Recurse -Filter *.java)
```

> `AntiCheatBridge` 引用目标客户端的反作弊类（`com.mclans.addon.ioup.*`）。若你没有该客户端 jar，可 temporarily 排除 `AntiCheatBridge.java` 编译（其余功能不受影响），或自备对应 jar 加入 classpath。

## 4. 打包

按 `build/MANIFEST.MF`（含 `FMLCorePlugin`/`Mod` 声明视版本）把 `build/classes-mod` 打成 jar：

```
jar cfm build/optifine_render_ext-1.12.2.jar build/MANIFEST.MF -C build/classes-mod .
```

放入客户端 `mods/`。网页控制台默认 `127.0.0.1:18766`（多开递增到 18785）；跨机访问加 `-Dmcproj.web.bind=0.0.0.0 -Dmcproj.web.token=<随机串>`。

## 5. 混淆说明（可选）

`build/tools/` 下的脚本为作者本地净化/轻混淆辅助（含绝对路径，**不建议直接公开运行**）；`build/obfuscation-map.tsv` 为标识符映射表，**不应随仓库公开**（会还原混淆）。公开源码已应用轻混淆；如需复现或还原，自行保管映射表。