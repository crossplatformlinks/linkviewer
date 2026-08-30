import os
def remove_ad_banner(filepath):
    with open(filepath, 'r') as f:
        content = f.read()
    import re
    # Remove include of view_ad_banner
    pattern = r'<include[^>]*id="@+id/ad_banner_container"[^>]*layout="@layout/view_ad_banner"[^>]*/>'
    content = re.sub(pattern, '', content, flags=re.DOTALL)
    # Remove app:layout_constraintBottom_toTopOf="@id/ad_banner_container" -> parent
    content = content.replace('app:layout_constraintBottom_toTopOf="@id/ad_banner_container"', 'app:layout_constraintBottom_toBottomOf="parent"')
    
    with open(filepath, 'w') as f:
        f.write(content)

remove_ad_banner("app/src/main/res/layout/fragment_browser_dialog.xml")
remove_ad_banner("app/src/main/res/layout/activity_browser.xml")
