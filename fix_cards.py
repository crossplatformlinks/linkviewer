import os
import re

def process_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    if "<com.google.android.material.card.MaterialCardView" in content:
        # replace opening tag
        content = re.sub(
            r'<com\.google\.android\.material\.card\.MaterialCardView',
            r'<FrameLayout\n    android:background="@drawable/bg_elevated_md"\n    android:elevation="4dp"\n    android:clipToOutline="true"',
            content
        )
        # remove app:card... attributes
        content = re.sub(r'app:cardBackgroundColor="[^"]+"', '', content)
        content = re.sub(r'app:cardCornerRadius="[^"]+"', '', content)
        content = re.sub(r'app:cardElevation="[^"]+"', '', content)
        content = re.sub(r'app:strokeColor="[^"]+"', '', content)
        content = re.sub(r'app:strokeWidth="[^"]+"', '', content)
        
        # replace closing tag
        content = re.sub(
            r'</com\.google\.android\.material\.card\.MaterialCardView>',
            r'</FrameLayout>',
            content
        )
        
        with open(filepath, 'w') as f:
            f.write(content)
            
for root, dirs, files in os.walk('app/src/main/res/layout'):
    for file in files:
        if file.endswith('.xml'):
            process_file(os.path.join(root, file))
