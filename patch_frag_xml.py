import re

files = [
    "app/src/main/res/layout/fragment_global_settings.xml",
    "app/src/main/res/layout/fragment_about.xml",
    "app/src/main/res/layout/fragment_bookmarks.xml",
    "app/src/main/res/layout/fragment_recent.xml"
]

for filepath in files:
    with open(filepath, 'r') as f:
        content = f.read()
    
    # remove include by id
    pattern = r'<include[^>]*id="@+id/ad_banner_container"[^>]*/>'
    content = re.sub(pattern, '', content, flags=re.DOTALL)
    
    with open(filepath, 'w') as f:
        f.write(content)
