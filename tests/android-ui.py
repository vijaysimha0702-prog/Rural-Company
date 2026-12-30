import re,subprocess,time,xml.etree.ElementTree as ET
def adb(*args):
 return subprocess.check_output(['adb',*args])
def find(text):
 for _ in range(4):
  time.sleep(1)
  adb('shell','uiautomator','dump','/sdcard/s.xml')
  root=ET.fromstring(adb('exec-out','cat','/sdcard/s.xml'))
  for e in root.iter('node'):
   if text in e.get('text','') or text in e.get('content-desc',''):
    return [int(i) for i in re.findall(r'\d+',e.get('bounds'))]
 raise AssertionError(text)
def click(text):
 x,y,u,v=find(text)
 adb('shell','input','tap',str((x+u)//2),str((y+v)//2))
def screenshot(name):
 with open('screens/'+name+'.png','wb') as f:f.write(adb('exec-out','screencap','-p'))
find('Categories')
screenshot('home')
click('Appliances')
click('View details')
find('What’s included')
screenshot('detail')
click('Add to cart')
click('View cart')
find('Payment summary')
screenshot('cart')
click("Apply RURAL10")
find("Remove coupon")
click("Continue with mobile")
click("Get test code")
find("Verify demo code")
click("Cancel")
adb('shell','am','start','-W','-n','com.ruralcompany.preview.partner/rc.Main')
find('Work queue')
screenshot('partner')
print('PASS both launches, category, details, add, checkout')
