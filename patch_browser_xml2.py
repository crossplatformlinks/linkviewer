import os
import re

def clean(filepath):
    with open(filepath, 'r') as f:
        content = f.read()
    
    # regex for include with ad_banner_container
    pattern = r'<include\s+android:id="@+id/ad_banner_container"[^>]*/>'
    content = re.sub(pattern, '', content, flags=re.DOTALL)
    
    # replace constraint
    content = content.replace('app:layout_constraintBottom_toTopOf="@id/ad_banner_container"', 'app:layout_constraintBottom_toBottomOf="parent"')
    
    with open(filepath, 'w') as f:
        f.write(content)

clean("app/src/main/res/layout/activity_browser.xml")
