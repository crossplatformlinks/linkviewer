filepath = 'app/src/main/res/layout/activity_file_explorer.xml'
with open(filepath, 'r') as f:
    content = f.read()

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
        app:layout_constraintBottom_toTopOf="@id/bottom_action_bar"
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
    content = content.replace('    <!-- Fixed AdMob Banner -->', fab_xml + '\n    <!-- Fixed AdMob Banner -->')

with open(filepath, 'w') as f:
    f.write(content)
