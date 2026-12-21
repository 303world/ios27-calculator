#!/usr/bin/env python3
"""Push local HEAD to origin/main through the GitHub Git Data API when git HTTPS is flaky."""
import base64, json, subprocess, sys, os

REPO = "303world/ios27-calculator"
ROOT = "/var/minis/workspace/ioscalc"

def gh(*args, data=None):
    cmd = ["gh", "api", *args]
    if data is not None:
        cmd += ["--input", "-"]
        p = subprocess.run(cmd, input=json.dumps(data), capture_output=True, text=True, cwd=ROOT)
    else:
        p = subprocess.run(cmd, capture_output=True, text=True, cwd=ROOT)
    if p.returncode != 0:
        raise SystemExit(f"gh failed: {' '.join(args)}\n{p.stderr}")
    out = p.stdout.strip()
    try:
        return json.loads(out)
    except Exception:
        return out

files = subprocess.run(["git", "show", "--name-only", "--format=", "HEAD"], capture_output=True, text=True, cwd=ROOT).stdout.split()
msg = subprocess.run(["git", "log", "-1", "--format=%B", "HEAD"], capture_output=True, text=True, cwd=ROOT).stdout.strip()

ref = gh(f"repos/{REPO}/git/ref/heads/main")
parent = ref["object"]["sha"]
parent_commit = gh(f"repos/{REPO}/git/commits/{parent}")
base_tree = parent_commit["tree"]["sha"]

tree_items = []
for f in files:
    with open(os.path.join(ROOT, f), "rb") as fh:
        b64 = base64.b64encode(fh.read()).decode()
    blob = gh(f"repos/{REPO}/git/blobs", "-X", "POST", data={"content": b64, "encoding": "base64"})
    tree_items.append({"path": f, "mode": "100644", "type": "blob", "sha": blob["sha"]})
    print("blob", f, blob["sha"][:8])

tree = gh(f"repos/{REPO}/git/trees", "-X", "POST", data={"base_tree": base_tree, "tree": tree_items})
commit = gh(f"repos/{REPO}/git/commits", "-X", "POST", data={"message": msg, "tree": tree["sha"], "parents": [parent]})
upd = gh(f"repos/{REPO}/git/refs/heads/main", "-X", "PATCH", data={"sha": commit["sha"], "force": False})
print("pushed", commit["sha"][:10], "->", upd["object"]["sha"][:10])
