import os

files_to_fix = [
    'app/src/main/res/layout/activity_file_explorer.xml',
    'app/src/main/res/layout/activity_main.xml',
    'app/src/main/res/layout/activity_reader.xml',
    'app/src/main/res/layout/nav_header.xml',
    'app/src/main/res/layout/overlay_tab_switcher.xml'
]

for filepath in files_to_fix:
    if os.path.exists(filepath):
        with open(filepath, 'r') as f:
            content = f.read()
        
        # Replace background="@color/surface" with elevation for containers
        # We'll do a simple replace, but we need to inject elevation if it's not there.
        if 'android:background="@color/surface"' in content:
            # For MaterialToolbar, we should use bg_elevated_md.
            content = content.replace('android:background="@color/surface"', 'android:background="@drawable/bg_elevated_md" android:elevation="4dp" android:clipToOutline="true"')
        
        with open(filepath, 'w') as f:
            f.write(content)

