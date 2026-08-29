from bs4 import BeautifulSoup, Tag
import sys

def process_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()
    
    soup = BeautifulSoup(content, 'xml')
    # container is ScrollView -> LinearLayout
    container = soup.find('ScrollView').find('LinearLayout')
    
    groups = []
    current_group = None
    
    for child in list(container.children):
        if not isinstance(child, Tag):
            continue
            
        # Headers have textAllCaps="true" and textColor="@color/accent"
        is_header = child.name == 'TextView' and child.get('android:textAllCaps') == 'true' and child.get('android:textColor') == '@color/accent'
        
        if is_header:
            current_group = {'header': child, 'rows': []}
            groups.append(current_group)
        else:
            if current_group is not None:
                current_group['rows'].append(child)
            else:
                pass # ignore elements before first header? Wait, there shouldn't be any.
                
    container.clear()
    
    for group in groups:
        container.append(group['header'])
        
        card = soup.new_tag('LinearLayout')
        card['android:layout_width'] = 'match_parent'
        card['android:layout_height'] = 'wrap_content'
        card['android:orientation'] = 'vertical'
        card['android:background'] = '@drawable/bg_elevated_lg'
        card['android:elevation'] = '8dp'
        card['android:layout_marginHorizontal'] = '16dp'
        card['android:layout_marginBottom'] = '16dp'
        card['android:clipToOutline'] = 'true'
        
        for row in group['rows']:
            card.append(row)
            
        container.append(card)
        
    with open(filepath, 'w') as f:
        f.write(str(soup))
        
process_file('app/src/main/res/layout/activity_browser_settings.xml')
