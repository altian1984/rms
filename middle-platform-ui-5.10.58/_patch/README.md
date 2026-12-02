# iRMS 5.10.58 UI 补丁说明

## 改了什么

| 项 | 内容 |
|---|---|
| 目标文件 | `dist/js/519.6f6b6e28.chunk.js` |
| 原逻辑 | `F.includes(I.zM.SIMULATOR) && <Button type="primary">新增</Button>` |
| 改后 | `!0 && <Button type="primary">新增</Button>` |
| 效果 | 监控页「资源 → 载具」打开的「载具管理」弹窗，任何账号都能看到「新增」按钮 |
| 影响范围 | 只此一处表达式。表单、校验、接口、其它按钮（含「虚拟载具」仍受权限控制）均未改动 |
| 字节变化 | 3303 → 3279（改后已 `node --check` 通过） |

`F` 是组件里 `currentUser.authorityKeys` 的 useSelector 结果，改后该变量不再被使用，
不影响运行（打包产物无未使用变量检查）。

## 文件

- `519.6f6b6e28.chunk.js.orig`：原始文件，回滚用
- `patch_add_button.py`：可复现的补丁脚本（幂等校验：命中数必须为 1）
- 产物：`C:\Users\YF\Downloads\middle-platform-ui-5.10.58.tar.gz`（19,328,926 字节）
- 原包备份：`C:\Users\YF\Downloads\middle-platform-ui-5.10.58.orig.tar.gz`

## 发布包结构

与原始包一致：顶层只有 `dist/`，445 个条目（433 文件 + 12 目录），
逐文件比对后**仅** `dist/js/519.6f6b6e28.chunk.js` 有差异；属主已归一为 `0/0`，权限 644/755。

## 部署注意

1. **文件名没变**（`519.6f6b6e28.chunk.js`），浏览器和 CDN/nginx 可能仍用旧缓存。
   部署后请强制刷新（Ctrl+F5），或在 nginx 上清一次该目录缓存；
   必要时把 `index.html` 里入口脚本的 `?2e60535343e896ac7de1` 指纹改掉，一次性刷新全部客户端。
2. 若后端对 `/platform/load/**` 做了权限校验，按钮能点但保存可能返回 403——
   这个补丁只放开前端渲染，不动后端鉴权。遇到 403 就只能给角色补「仿真模拟」权限。

## 回滚

```bash
cp _patch/519.6f6b6e28.chunk.js.orig dist/js/519.6f6b6e28.chunk.js
# 或直接用 orig.tar.gz 重新发布
```
