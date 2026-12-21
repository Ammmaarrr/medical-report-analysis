import sys, collections, xml.etree.ElementTree as ET
ns={'p':'http://pmd.sourceforge.net/report/2.0.0'}
t=ET.parse('target/pmd.xml'); n=0; by=collections.Counter()
for f in t.getroot().findall('p:file',ns):
    for v in f.findall('p:violation',ns):
        n+=1; by[v.get('rule')]+=1
for rule,c in by.most_common(): print(f"{c:>3}  {rule}")
print(f"TOTAL PMD violations: {n}")
