# -*- coding: utf-8 -*-
"""
iRMS 5.10.58 UI 补丁：载具管理弹窗的「新增」按钮去掉仿真权限门控

改动点（唯一一处）：
  dist/js/519.6f6b6e28.chunk.js
  F.includes(I.zM.SIMULATOR)&&<Button>新增</Button>
  →
  !0&&<Button>新增</Button>

语义：原条件为「当前用户 authorityKeys 含 /Map/map/simulation 才渲染新增」，
      改为恒真，任何账号都能看到新增按钮。其余逻辑、表单、接口一律不动。
"""
import sys, os, shutil

JS = r"D:/personal/middle-platform-ui-5.10.58/dist/js/519.6f6b6e28.chunk.js"
BAK = r"D:/personal/middle-platform-ui-5.10.58/_patch/519.6f6b6e28.chunk.js.orig"

OLD = "F.includes(I.zM.SIMULATOR)&&"
NEW = "!0&&"

with open(JS, encoding="utf-8") as f:
    src = f.read()

n = src.count(OLD)
print("命中原串次数:", n)
if n != 1:
    sys.exit("预期命中 1 处，实际 %d 处，终止" % n)

if not os.path.exists(BAK):
    shutil.copy2(JS, BAK)
    print("已备份 ->", BAK)

out = src.replace(OLD, NEW)
if out == src:
    sys.exit("替换未生效")

with open(JS, "w", encoding="utf-8", newline="") as f:
    f.write(out)

print("改写完成，字节 %d -> %d" % (len(src.encode()), len(out.encode())))
print("残留门控:", out.count("includes(I.zM.SIMULATOR)"))
