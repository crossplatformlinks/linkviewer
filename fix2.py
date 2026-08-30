import re
files = [
    "app/src/main/res/layout/fragment_recent.xml",
    "app/src/main/res/layout/fragment_about.xml",
    "app/src/main/res/layout/fragment_bookmarks.xml",
    "app/src/main/res/layout/fragment_permission_rationale.xml"
]
for f in files:
    with open(f, 'r') as file:
        c = file.read()
    c = re.sub(r'<include[^>]*/>', '', c)
    with open(f, 'w') as file:
        file.write(c)
