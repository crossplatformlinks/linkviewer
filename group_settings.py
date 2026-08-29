from bs4 import BeautifulSoup, Tag
import sys

def process_fragment_global_settings(filepath):
    with open(filepath, 'r') as f:
        content = f.read()
    
    soup = BeautifulSoup(content, 'xml')
    # find the container of the rows, which is the LinearLayout inside ScrollView
    container = soup.find('ScrollView').find('LinearLayout')
    
    # We want to group elements.
    groups = []
    current_group = None
    
    for child in list(container.children):
        if not isinstance(child, Tag):
            continue
        
        # Check if it's a section header
        is_header = child.name == 'TextView' and child.get('style') == '@style/TextAppearance.LinkViewer.Section'
        
        if is_header:
            current_group = {'header': child, 'rows': []}
            groups.append(current_group)
        else:
            if current_group is not None:
                current_group['rows'].append(child)
            else:
                pass # before first header?
                
    # Now rebuild container
    container.clear()
    
    for group in groups:
        container.append(group['header'])
        
        # Create a card container
        card = soup.new_tag('LinearLayout')
        card['android:layout_width'] = 'match_parent'
        card['android:layout_height'] = 'wrap_content'
        card['android:orientation'] = 'vertical'
        card['android:background'] = '@drawable/bg_elevated_lg'
        card['android:elevation'] = '8dp'
        card['android:layout_marginHorizontal'] = '@dimen/spacing_md'
        card['android:layout_marginBottom'] = '@dimen/spacing_md'
        card['android:clipToOutline'] = 'true'
        
        for row in group['rows']:
            # wait, they have paddings, they will fit perfectly
            card.append(row)
            
        container.append(card)
        
    with open(filepath, 'w') as f:
        f.write(str(soup))
        
process_fragment_global_settings('app/src/main/res/layout/fragment_global_settings.xml')
