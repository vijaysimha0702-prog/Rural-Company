import os,re,subprocess,time,xml.etree.ElementTree as ET
package_prefix=os.environ.get('RC_PACKAGE_PREFIX','com.ruralcompany.preview')
def adb(*args):
 return subprocess.check_output(['adb',*args])
def find(text):
 for _ in range(4):
  time.sleep(1)
  adb('shell','uiautomator','dump','/sdcard/s.xml')
  root=ET.fromstring(adb('exec-out','cat','/sdcard/s.xml'))
  for e in root.iter('node'):
   if text.casefold() in e.get('text','').casefold() or text.casefold() in e.get('content-desc','').casefold():
    return [int(i) for i in re.findall(r'\d+',e.get('bounds'))]
 screenshot('failure')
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
# Demo-only code rendered locally by the test build. No SMS or actual login.
tree=adb('exec-out','cat','/sdcard/s.xml').decode()
code=re.search(r'Test code: (\d{6})',tree).group(1)
click('Six-digit test code')
adb('shell','input','text',code)
if b'mInputShown=true' in adb('shell','dumpsys','input_method'):
 adb('shell','input','keyevent','4')
def exact_button(name):
 time.sleep(1)
 adb('shell','uiautomator','dump','/sdcard/s.xml')
 root=ET.fromstring(adb('exec-out','cat','/sdcard/s.xml'))
 for e in root.iter('node'):
  if e.get('text','').casefold()==name.casefold():
   x,y,u,v=map(int,re.findall(r'\d+',e.get('bounds')))
   adb('shell','input','tap',str((x+u)//2),str((y+v)//2))
   return
 screenshot('failure')
 raise AssertionError(name)
exact_button('Verify')
find('Schedule your visit')
click('House, village')
adb('shell','input','text','SampleTown')
if b'mInputShown=true' in adb('shell','dumpsys','input_method'):
 adb('shell','input','keyevent','4')
adb('shell','input','swipe','540','1550','540','390','500')
click('Book test visit')
find('Awaiting partner')
screenshot('confirmed')
adb('shell','am','start','-W','-n',f'{package_prefix}.partner/rc.Main')
find('Accept job')
screenshot('partner')
for step in ['Accept job','Start work','Complete']:
 click(step)
 exact_button('Confirm')
find('Completed')
adb('shell','am','start','-W','-n',f'{package_prefix}.app/rc.Main')
click('Bookings')
find('Completed')
screenshot('complete')
print('PASS both apps, category, cart, coupon, demo verification, booking, partner acceptance, start and completion')
