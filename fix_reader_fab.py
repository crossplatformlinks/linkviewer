from bs4 import BeautifulSoup
import re

filepath = 'app/src/main/res/layout/activity_reader.xml'
with open(filepath, 'r') as f:
    content = f.read()

# Add the FAB before the ad_banner_container
fab_xml = """
    <!-- In-app floating browser button -->
    <FrameLayout
        android:id="@+id/fab_browser"
        android:layout_width="52dp"
        android:layout_height="52dp"
        android:background="@drawable/bg_fab_browser"
        android:elevation="12dp"
        android:visibility="visible"
        android:layout_marginEnd="@dimen/spacing_md"
        android:layout_marginBottom="@dimen/spacing_md"
        app:layout_constraintBottom_toTopOf="@id/reader_bottom_bar"
        app:layout_constraintEnd_toEndOf="parent">
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center"
            android:text="🌐"
            android:textSize="22sp" />
    </FrameLayout>
"""
if "fab_browser" not in content:
    content = content.replace('    <include\n        android:id="@+id/ad_banner_container"', fab_xml + '\n    <include\n        android:id="@+id/ad_banner_container"')

with open(filepath, 'w') as f:
    f.write(content)
