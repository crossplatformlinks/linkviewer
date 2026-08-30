import re
with open("app/src/main/res/layout/fragment_browser_dialog.xml", "r") as f:
    c = f.read()
# Replace the ad_banner_container include and bottom nav constraint
c = re.sub(r'<include[^>]*id="@+id/ad_banner_container"[^>]*/>', '', c, flags=re.DOTALL)
c = c.replace('app:layout_constraintBottom_toTopOf="@id/ad_banner_container"', 'app:layout_constraintBottom_toBottomOf="parent"')
with open("app/src/main/res/layout/fragment_browser_dialog.xml", "w") as f:
    f.write(c)
