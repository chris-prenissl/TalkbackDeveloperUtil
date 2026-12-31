---
name: maintain-agent-skills
description: Where this repository keeps its agent skills and how to add or edit one. Use when creating, changing or removing a skill here, or when skills-lock.json reports a skill as modified.
metadata:
  internal: true
---

# Agent skills in this repository

| Kind                                  | Real files                                      | Tracked                                      |
|---------------------------------------|-------------------------------------------------|----------------------------------------------|
| Public, for users of the MCP server   | `skills/`, linked from `.agents/skills/`        | yes                                          |
| Internal, for work on this repository | `.agents/skills/`, `metadata.internal: true`    | yes, through an exception in `.gitignore`    |
| Third-party                           | `.agents/skills/`, pinned in `skills-lock.json` | no, redistributing them is the authors' call |

`.claude/skills/` holds only local links into `.agents/skills/` and is ignored.

Keep tool and command facts in `talkback-remote-control` only. `talkback-screen-audit` builds on it.

## Add

- Public: a folder in `skills/`, a lock entry with `sourceType: local`, and the links `ln -s ../../skills/<skill> .agents/skills/<skill>` and `ln -s ../../.agents/skills/<skill> .claude/skills/<skill>`.
- Internal: a folder in `.agents/skills/`, `!.agents/skills/<skill>/` in `.gitignore`, the second link, and a row in `CLAUDE.md`. No lock entry.

## Edit a public skill

Refresh its `computedHash` in `skills-lock.json` by hand. `npx skills add` on a path in `skills/` would replace the local link. For a skill with a single file:

```bash
python3 -c "import hashlib,sys; b=open(sys.argv[1],'rb').read(); print(hashlib.sha256(b'SKILL.md\0'+str(len(b)).encode()+b'\0'+b).hexdigest())" skills/<skill>/SKILL.md
```

`npx skills list` marks a copy that differs from the lock as `modified`.
