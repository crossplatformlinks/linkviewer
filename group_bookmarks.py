from bs4 import BeautifulSoup, Tag
import sys

def process_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()
    
    soup = BeautifulSoup(content, 'xml')
    # container is the root LinearLayout
    container = soup.find('LinearLayout')
    
    children = list(container.children)
    title_row = None
    rows = []
    
    found_first_tag = False
    for child in children:
        if not isinstance(child, Tag):
            continue
        if not found_first_tag:
            title_row = child
            found_first_tag = True
        else:
            rows.append(child)
            
    # clear and rebuild
    container.clear()
    container['xmlns:android'] = "http://schemas.android.com/apk/res/android"
    container['android:layout_width'] = "match_parent"
    container['android:layout_height'] = "wrap_content"
    container['android:orientation'] = "vertical"
    container['android:padding'] = "@dimen/spacing_md"
    
    if title_row:
        container.append(title_row)
        
    card = soup.new_tag('LinearLayout')
    card['android:layout_width'] = 'match_parent'
    card['android:layout_height'] = 'wrap_content'
    card['android:orientation'] = 'vertical'
    card['android:background'] = '@drawable/bg_elevated_lg'
    card['android:elevation'] = '8dp'
    card['android:layout_marginTop'] = '@dimen/spacing_xs'
    card['android:clipToOutline'] = 'true'
    
    for row in rows:
        card.append(row)
        
    container.append(card)
        
    with open(filepath, 'w') as f:
        f.write(str(soup))
        
process_file('app/src/main/res/layout/bottom_sheet_bookmarks.xml')
