import re

content = open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt").read()

content = content.replace("synchronized(this) {", "return synchronized(this) {")
content = content.replace("return result\n        }", "result\n        }")
content = content.replace("return synchronized(this) {", "synchronized(this) {", 1) # Fix the evict method, oops wait

open("app/src/main/java/com/linkecosystem/linkviewer/utils/PdfTextExtractor.kt", "w").write(content)
