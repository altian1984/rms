# -*- coding: utf-8 -*-
"""
iRMS 5.10.58 UI 补丁 第三步：保留旧文件名的兼容副本

目的：改名的同时不把老客户端打断。
  - 老页面（index.html 被缓存）会请求 runtime.5d436d10.js 和 519.6f6b6e28.chunk.js
  - 如果这两个名字 404，监控页的载具弹窗会直接打不开
  - 所以两个旧名字各自保留一份「已打好补丁」的副本，任何缓存层级都拿到新逻辑
"""
import hashlib, os, sys

JS = r"D:/personal/middle-platform-ui-5.10.58/dist/js"
OLD_CHUNK = "519.6f6b6e28.chunk.js"
OLD_RT = "runtime.5d436d10.js"
OLD_HASH = "6f6b6e28"

files = os.listdir(JS)
new_chunk = [f for f in files if f.startswith("519.") and f.endswith(".chunk.js") and OLD_HASH not in f]
new_rt = [f for f in files if f.startswith("runtime.") and f.endswith(".js") and "runtime." + "" not in ("",)]
new_rt = [f for f in new_rt if f != OLD_RT]
if len(new_chunk) != 1 or len(new_rt) != 1:
    sys.exit("定位新文件失败: chunk=%s runtime=%s" % (new_chunk, new_rt))
new_chunk, new_rt = new_chunk[0], new_rt[0]

# 1) 旧 chunk 名 = 已打补丁的新 chunk 内容
chunk_bytes = open(os.path.join(JS, new_chunk), "rb").read()
assert b"!0&&" in chunk_bytes, "新 chunk 里没有补丁内容"
open(os.path.join(JS, OLD_CHUNK), "wb").write(chunk_bytes)
print("兼容副本: %s （内容 = %s，已含补丁）" % (OLD_CHUNK, new_chunk))

# 2) 旧 runtime = 新 runtime 内容，但把 519 映射改回旧名，保证指向上面那份副本
rt = open(os.path.join(JS, new_rt), encoding="utf-8").read()
new_hash = hashlib.md5(chunk_bytes).hexdigest()[:8]
assert '519:"%s"' % new_hash in rt, "新 runtime 里没找到新映射"
rt_old = rt.replace('519:"%s"' % new_hash, '519:"%s"' % OLD_HASH)
open(os.path.join(JS, OLD_RT), "w", encoding="utf-8", newline="").write(rt_old)
print("兼容副本: %s （519 -> %s）" % (OLD_RT, OLD_HASH))

# 3) 自检：两条链路都指向存在且含补丁的文件
for name, rtname in ((new_chunk, new_rt), (OLD_CHUNK, OLD_RT)):
    s = open(os.path.join(JS, rtname), encoding="utf-8").read()
    h = s.split('519:"')[1][:8]
    target = os.path.join(JS, "519.%s.chunk.js" % h)
    ok = os.path.exists(target) and b"!0&&" in open(target, "rb").read()
    print("链路 %s -> 519.%s.chunk.js : %s" % (rtname, h, "OK" if ok else "FAIL"))
    assert ok
print("全部通过")
