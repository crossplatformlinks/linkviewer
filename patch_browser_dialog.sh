#!/bin/bash
sed -i '/<include/,/app:layout_constraintStart_toStartOf="parent" \/>/d' app/src/main/res/layout/fragment_browser_dialog.xml
sed -i 's/app:layout_constraintBottom_toTopOf="@id\/ad_banner_container"/app:layout_constraintBottom_toBottomOf="parent"/g' app/src/main/res/layout/fragment_browser_dialog.xml
