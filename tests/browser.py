from playwright.sync_api import sync_playwright
import os
with sync_playwright() as p:
 browser=p.chromium.launch(executable_path=os.getenv("CHROME","/usr/bin/chromium"),args=['--no-sandbox'])
 page=browser.new_page()
 page.set_default_timeout(6000)
 page.goto('http://127.0.0.1:8080')
 page.get_by_label('Admin key').fill(os.environ['ADMIN_TOKEN'])
 page.get_by_text('Open dashboard').click()
 page.get_by_text('Service overview').wait_for()
 page.get_by_label('AC cleaning',exact=True).fill('551')
 with page.expect_response('**/api/price/1/551') as r:
  page.get_by_text('Save',exact=True).first.click()
 assert r.value.ok
 page.get_by_label('Status').select_option('DONE')
 page.get_by_text('TEST_REFUNDED',exact=False).wait_for(state='hidden')
 assert page.locator('h3').count()==1
 page.set_viewport_size({'width':390,'height':844})
 assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
 page.get_by_text('Sign out').click()
 page.get_by_label('Admin key').wait_for()
 print('PASS Chromium login, edit price, filter bookings, mobile width, logout')
 browser.close()
