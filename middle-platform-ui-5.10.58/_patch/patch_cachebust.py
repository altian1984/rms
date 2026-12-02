# -*- coding: utf-8 -*-
"""
iRMS 5.10.58 UI 补丁 第二步：缓存失效（chunk 改名 + runtime 映射 + index.html 指纹）

背景：只改 519.*.chunk.js 的内容不够——文件名没变，浏览器/nginx 会继续用旧缓存，
      于是线上仍跑旧逻辑，表现为「改完发布还是看不到新增按钮」。

本脚本做三件事：
  1. 519.<旧hash>.chunk.js → 519.<新hash>.chunk.js（新 hash = 改后内容 md5 前 8 位）
  2. runtime.<旧>.js 里的 chunk 映射 519:"旧hash" → "新hash"，并把它自己改名为 runtime.<新hash>.js
  3. index.html 里 runtime 文件名与全站指纹 ?<旧> 一并更新

幂等：重复执行不会再次改名（找不到旧名就跳过）。
"""
import hashlib, os, re, shutil, sys

ROOT = r"D:/personal/middle-platform-ui-5.10.58/dist"
JS = os.path.join(ROOT, "js")
IDX = os.path.join(ROOT, "index.html")
BAKDIR = r"D:/personal/middle-platform-ui-5.10.58/_patch"
OLD_HASH = "6f6b6e28"
OLD_RUNTIME = "runtime.5d436d10.js"
OLD_STAMP = "2e60535343e896ac7de1"


def md5(path, n):
    return hashlib.md5(open(path, "rb").read()).hexdigest()[:n]


def main():
    chunk_old = os.path.join(JS, "519.%s.chunk.js" % OLD_HASH)
    if not os.path.exists(chunk_old):
        sys.exit("找不到 %s，可能已经改过名，请检查" % chunk_old)

    # --- 1. 给 519 chunk 换名 ---
    new_hash = md5(chunk_old, 8)
    chunk_new = os.path.join(JS, "519.%s.chunk.js" % new_hash)
    os.replace(chunk_old, chunk_new)
    print("chunk: 519.%s.chunk.js -> 519.%s.chunk.js" % (OLD_HASH, new_hash))

    # --- 2. runtime 映射 + 改名 ---
    rt_old = os.path.join(JS, OLD_RUNTIME)
    rt = open(rt_old, encoding="utf-8").read()
    if rt.count('519:"%s"' % OLD_HASH) != 1:
        sys.exit("runtime 中 519 映射未命中唯一一处")
    rt = rt.replace('519:"%s"' % OLD_HASH, '519:"%s"' % new_hash)
    rt_tmp = os.path.join(JS, "_runtime.new.js")
    open(rt_tmp, "w", encoding="utf-8", newline="").write(rt)
    new_rt_hash = md5(rt_tmp, 8)
    rt_new_name = "runtime.%s.js" % new_rt_hash
    rt_new = os.path.join(JS, rt_new_name)
    os.replace(rt_tmp, rt_new)
    if os.path.exists(rt_old):
        os.remove(rt_old)
    print("runtime: %s -> %s" % (OLD_RUNTIME, rt_new_name))

    # --- 3. index.html：runtime 文件名 + 指纹 ---
    html = open(IDX, encoding="utf-8").read()
    if html.count(OLD_RUNTIME) != 1:
        sys.exit("index.html 中 runtime 引用未命中唯一一处")
    html = html.replace(OLD_RUNTIME, rt_new_name)

    new_stamp = hashlib.md5((rt + html).encode("utf-8")).hexdigest()[:20]
    cnt = html.count(OLD_STAMP)
    html = html.replace(OLD_STAMP, new_stamp)
    open(IDX, "w", encoding="utf-8", newline="").write(html)
    print("index.html: 指纹 %s -> %s（替换 %d 处）" % (OLD_STAMP, new_stamp, cnt))

    # --- 4. 备份与自检 ---
    os.makedirs(BAKDIR, exist_ok=True)
    for src, name in ((rt_new, rt_new_name), (IDX, "index.patched.html")):
        dst = os.path.join(BAKDIR, name)
        if not os.path.exists(dst):
            shutil.copy2(src, dst)

    # 校验：runtime 映射指向的文件真实存在
    rt2 = open(rt_new, encoding="utf-8").read()
    m = re.search(r'519:"([0-9a-f]{8})"', rt2)
    assert m and m.group(1) == new_hash, "runtime 映射校验失败"
    assert os.path.exists(os.path.join(JS, "519.%s.chunk.js" % m.group(1))), "映射指向的文件不存在"
    assert OLD_HASH not in rt2, "runtime 中仍有旧 hash"
    assert OLD_RUNTIME not in open(IDX, encoding="utf-8").read(), "index.html 仍引用旧 runtime"
    print("自检通过：519 -> %s，runtime = %s，stamp = %s" % (new_hash, rt_new_name, new_stamp))


if __name__ == "__main__":
    main()
