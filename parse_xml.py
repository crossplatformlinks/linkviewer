from bs4 import BeautifulSoup

def process_file(filepath):
    with open(filepath, 'r') as f:
        soup = BeautifulSoup(f, 'xml')
    # ... logic ...
