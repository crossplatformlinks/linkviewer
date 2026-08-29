import re

files_to_process = [
    "app/src/main/res/layout/fragment_global_settings.xml",
    "app/src/main/res/layout/activity_browser_settings.xml",
    "app/src/main/res/layout/bottom_sheet_file_settings.xml"
]

def wrap_in_cards(content):
    # This is complex because we need to group elements between section headers.
    # We can split the content by the section headers.
    pass

