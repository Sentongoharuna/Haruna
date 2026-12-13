"""End-to-end checks for the offline comparison tool. Use the Android run 327 camera files."""
import json, sys, shutil, hashlib, time
from pathlib import Path
from playwright.sync_api import sync_playwright

root=Path(sys.argv[1]).resolve()
page_file=Path(sys.argv[2]).resolve()
outdir=page_file.parent
main=root/'Camera-run.mp4'
second=root/'Clarity-Export-Test.mp4'
assert hashlib.sha256(main.read_bytes()).hexdigest()=='65f799a4bc62e1b5d96d4b5c170857ae5f646583274fdb86e18f8b5cb49cff5a'
summary=[]
with sync_playwright() as api:
    browser=api.chromium.launch(executable_path=shutil.which('google-chrome'),headless=True)
    print('Chrome version',browser.version,flush=True)
    for width,height in [(372,843),(834,925)]:
        page=browser.new_page(viewport={'width':width,'height':height},is_mobile=True,has_touch=True,device_scale_factor=1,accept_downloads=True)
        page.set_default_timeout(12000)
        fails=[]
        outbound=[]
        page.on('pageerror',lambda e:fails.append(str(e)))
        page.on('request',lambda r:outbound.append(r.url[:100]) if r.url.startswith(('http:','https:')) else None)
        page.on('console',lambda m:print(m.type,m.text[:180]) if m.type=='error' else None)
        page.goto(page_file.as_uri())
        q=page.locator
        def wait(expression):
            # Poll from the test driver, preserving the offline page's strict CSP.
            deadline=time.monotonic()+12
            while time.monotonic()<deadline:
                if page.evaluate(expression):
                    return
                page.wait_for_timeout(40)
            raise AssertionError(expression)
        def no_overflow():
            assert page.evaluate('document.documentElement.scrollWidth <= document.documentElement.clientWidth'), 'Layout overflows screen'
        try:
            wait("pics.every(x=>x instanceof HTMLImageElement&&x.naturalWidth===2304)")
            no_overflow()
            q('#ca').set_input_files(main)
            wait('clips[0].result && !snap.disabled && available().length===1')
            assert page.evaluate('clips[0].result.frames')==22
            q('#snap').click()
            assert q('#wipe').input_value()=='100'
            q('#cb').set_input_files(second)
            wait('clips[1].result && !snap.disabled && available().length===2')
            no_overflow()
            assert page.evaluate('clips[1].result.frames')==48
            q('#together').click()
            wait('clips.every(c=>c.video.currentTime>0.08 && !c.video.paused)')
            q('#together').click()
            wait('clips.every(c=>c.video.paused)')
            page.evaluate("timeline.value=0.45;timeline.dispatchEvent(new Event('input'))")
            wait('!snap.disabled && clips.every(c=>Math.abs(c.video.currentTime-0.45)<0.025)')
            page.evaluate("document.getElementById('videos').scrollIntoView()")
            page.screenshot(path=outdir/f'Clips-{width}.png')
            with page.expect_download() as dl:
                q('#report').click()
            dl.value.save_as(outdir/f'Check-{width}.txt')
            report=(outdir/f'Check-{width}.txt').read_text()
            assert 'Frames   22' in report and 'Frames   48' in report
            assert main.name not in report and second.name not in report
            q('#snap').click()
            assert q('#wipe').input_value()=='50' and q('#scale').input_value()=='1'
            assert page.evaluate("pics.every(x=>x instanceof HTMLCanvasElement && x.width>1 && x.height>1 && x.getContext('2d').getImageData(0,0,x.width,x.height).data.some((v,i)=>i%4!==3&&v>10))")
            q('#wipe').press('ArrowRight')
            wait("document.getElementById('pos').value.includes('51%')")
            q('#scale').select_option('0')
            page.evaluate("document.getElementById('photos').scrollIntoView()")
            page.screenshot(path=outdir/f'Frames-{width}.png')
            q('#clearClips').click()
            assert q('#report').is_disabled() and q('#snap').is_disabled()
            wait('pics.every(x=>x instanceof HTMLImageElement)')
            q('#a').set_input_files(root/'Photo-Camera.jpg')
            wait("pics[0].naturalWidth===1856 || pics[0].naturalHeight===1856")
            q('#reset').click()
            wait("pics.every(x=>x instanceof HTMLImageElement&&x.naturalWidth===2304)")
            q('#scale').select_option('4')
            q('#pane').press('ArrowRight')
            assert page.evaluate('fx>.5')
            q('#center').click()
            assert page.evaluate('fx==.5')
            no_overflow()
            # Bad indexes must leave the rest of the tool usable.
            q('#ca').set_input_files({'name':'broken.mp4','mimeType':'video/mp4','buffer':b'invalid'})
            wait("document.getElementById('statsa').textContent.includes('Timing unavailable')")
            assert q('#report').is_disabled()
            q('#clearClips').click()
            assert not fails and not outbound,(fails,outbound)
            summary.append({'Chrome':browser.version,'width':width,'height':height,'local_only':True,'two_video_playback':True,'seek_and_pause':True,'decoded_frame_split':True,'report_download':True,'photo_import_zoom_and_pan':True,'bad_file_handling':True})
            print('PASS',summary[-1],flush=True)
        finally:
            if len(summary)<1 or summary[-1]['width']!=width:
                print('state',page.evaluate("Array.from(document.querySelectorAll('video')).map(v=>[v.videoWidth,v.videoHeight,v.readyState,v.error?.message])"),fails,outbound,flush=True)
                page.screenshot(path=outdir/f'Error-{width}.png')
            page.close()
    browser.close()
(outdir/'Browser-tests.json').write_text(json.dumps(summary,indent=2))
