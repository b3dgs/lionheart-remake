"""Run the page of the game in a real browser, without a window, and check that it starts and draws.

Usage: python3 -I scripts/check-web.py [--page <folder>] [--browser <executable>] [--build wasm|js] [--save <folder>]

The page is written by "./web/gradlew -p web webPage", in web/build/web. The script serves it on the loopback, opens it
in Chrome or Chromium, once for each output (WebAssembly and JavaScript, both without --build), and adds to it a probe
that waits for the end of the loading, starts the story, listens to the music of the intro, skips the intro, goes
past the picture to the first stage and sends what it saw. The probe refuses to extend the memory of WebAssembly, as the
browser of a phone may. A run passes when the game started, its music goes on, it still draws in the first stage, its
picture has several colors and the page raised no error. No development file of the data (provenance.json, a playtest)
may be in the page. --save keeps the pictures.
Standard library only. Exit code: 0 when every run passed, 1 when one failed, 2 without page or browser.
"""
import argparse
import base64
import functools
import http.server
import json
from pathlib import Path
import queue
import shutil
import subprocess
import sys
import tempfile
import threading
import zipfile

ROOT = Path(__file__).resolve().parent.parent
PAGE = ROOT / "web" / "build" / "web"
BROWSERS = ("google-chrome", "chromium", "chromium-browser", "/opt/pw-browsers/chromium")
OPTIONS = ("--headless=new", "--no-first-run", "--no-sandbox", "--window-size=1280,810", "--enable-unsafe-swiftshader",
           "--autoplay-policy=no-user-gesture-required")
TIMEOUT = 90
MIN_COLORS = 8
MIN_HEARD = 40
MIN_FRAMES = 5
DEVELOPMENT_FILES = ("provenance.json",)
DEVELOPMENT_FOLDERS = ("playtests",)
PROBE = """<script>
(function() {
    var errors = [], start = performance.now(), played = 0, heard = 0, frames = 0;
    var MENU = 3000, INTRO = 8000, LISTENED = 3000, SKIPPED = 5000, STAGE = 12000, WATCHED = 2000, KEY = 150;
    function message(value) { return String(value && (value.stack || value.message) || value).slice(0, 2000); }
    window.addEventListener('error', function(event) { errors.push(message(event.error || event.message)); });
    window.addEventListener('unhandledrejection', function(event) { errors.push(message(event.reason)); });
    var error = console.error;
    console.error = function() { errors.push(message(arguments[0])); error.apply(console, arguments); };
    if (window.WebAssembly) {
        var Memory = WebAssembly.Memory;
        WebAssembly.Memory = function(limits) {
            return new Memory(Object.assign({}, limits, {maximum: limits.initial}));
        };
        WebAssembly.Memory.prototype = Memory.prototype;
    }
    var get = HTMLCanvasElement.prototype.getContext;
    HTMLCanvasElement.prototype.getContext = function(type, options) {
        var kept = type.indexOf('webgl') === 0 ? Object.assign({}, options, {preserveDrawingBuffer: true}) : options;
        return get.call(this, type, kept);
    };
    var play = AudioBufferSourceNode.prototype.start;
    AudioBufferSourceNode.prototype.start = function() {
        if (this.buffer.getChannelData(0).some(function(sample) { return Math.abs(sample) > 0.001; })) {
            heard++;
        }
        return play.apply(this, arguments);
    };
    var next = window.requestAnimationFrame;
    window.requestAnimationFrame = function(callback) {
        return next.call(window, function(time) {
            frames++;
            callback(time);
        });
    };
    function wait(time) { return new Promise(function(done) { setTimeout(done, time); }); }
    async function press(code) {
        for (var type of ['keydown', 'keyup']) {
            var event = new KeyboardEvent(type, {code: code, key: code, bubbles: true, cancelable: true});
            document.getElementById('game').dispatchEvent(event);
            await wait(KEY);
        }
    }
    // Starts the story from the menu, listens to the end of the first seconds of the intro, skips it, then
    // leaves the picture.
    async function playIntro() {
        await wait(MENU);
        for (var line = 0; line < 3; line++) {
            await press('ArrowDown');
        }
        await press('Space');
        await wait(INTRO);
        heard = 0;
        await wait(LISTENED);
        var music = heard;
        await press('Space');
        await wait(SKIPPED);
        await press('Space');
        await wait(STAGE);
        frames = 0;
        await wait(WATCHED);
        send(true, music, frames);
    }
    function send(started, music, drawn) {
        var small = document.createElement('canvas'), colors = new Set(), canvas = document.getElementById('game');
        small.width = 480;
        small.height = Math.round(480 * canvas.height / canvas.width);
        var context = get.call(small, '2d');
        context.drawImage(canvas, 0, 0, small.width, small.height);
        var data = context.getImageData(0, 0, small.width, small.height).data;
        for (var i = 0; i < data.length; i += 4) {
            colors.add(data[i] << 16 | data[i + 1] << 8 | data[i + 2]);
        }
        fetch('result', {method: 'POST', body: JSON.stringify({started: started, seconds: played / 1000,
            colors: colors.size, music: music, frames: drawn, errors: errors, picture: small.toDataURL('image/png').split(',')[1]})});
    }
    window.addEventListener('DOMContentLoaded', function() {
        var timer = setInterval(function() {
            var loading = document.getElementById('progress');
            if (!loading && !played) {
                played = performance.now() - start;
                playIntro();
            }
            if (!loading || errors.length || performance.now() - start > 60000) {
                clearInterval(timer);
                if (loading) {
                    send(false, 0, 0);
                }
            }
        }, 100);
    });
})();
</script>
"""


class Handler(http.server.SimpleHTTPRequestHandler):
    """Gives the files of the page, its index with the probe, and takes the result."""

    extensions_map = {**http.server.SimpleHTTPRequestHandler.extensions_map, ".wasm": "application/wasm"}

    def do_GET(self):
        """Give a file, or the index with the probe before its other scripts."""
        if self.path.split("?")[0] != "/":
            super().do_GET()
            return
        index = Path(self.directory, "index.html").read_text(encoding="utf-8")
        body = index.replace("<head>", "<head>" + PROBE, 1).encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_POST(self):
        """Take the result of the probe."""
        self.server.results.put(json.loads(self.rfile.read(int(self.headers.get("Content-Length", 0)))))
        self.send_response(204)
        self.end_headers()

    def log_message(self, *arguments):
        """Write nothing for a request."""


def development_files(page):
    """Return the development files of the data in a page, in its ZIP files too."""
    names = []
    for path in sorted(Path(page).rglob("*")):
        if path.is_file():
            name = path.relative_to(page).as_posix()
            names.append(name)
            if path.suffix == ".zip":
                with zipfile.ZipFile(path) as zipped:
                    names += [name + "/" + entry for entry in zipped.namelist()]
    return [name for name in names if name.split("/")[-1] in DEVELOPMENT_FILES
            or set(name.split("/")[:-1]) & set(DEVELOPMENT_FOLDERS)]


def judge(result):
    """Return the problems of a result, None when the page sent nothing."""
    if result is None:
        return [f"the page sent no result in {TIMEOUT} s"]
    problems = ["an error: " + error for error in result["errors"]]
    if not result["started"]:
        problems.append("the game did not start")
    else:
        if result["music"] < MIN_HEARD:
            problems.append(f"the music of the intro stopped: {result['music']} buffer(s) heard, {MIN_HEARD} at least "
                            "are expected")
        if result["frames"] < MIN_FRAMES:
            problems.append(f"the game stopped before the first stage: {result['frames']} frame(s), {MIN_FRAMES} at "
                            "least are expected")
        if result["colors"] < MIN_COLORS:
            problems.append(f"the picture has {result['colors']} color(s), {MIN_COLORS} at least are expected")
    return problems


def run(browser, page, build):
    """Open one output of the page in the browser and return its result, None when it sent nothing."""
    handler = functools.partial(Handler, directory=str(page))
    with http.server.ThreadingHTTPServer(("127.0.0.1", 0), handler) as server, \
            tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as profile:
        server.results = queue.Queue()
        threading.Thread(target=server.serve_forever, daemon=True).start()
        address = f"http://127.0.0.1:{server.server_address[1]}/?build={build}"
        process = subprocess.Popen([browser, *OPTIONS, "--user-data-dir=" + profile, address],
                                   stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        try:
            return server.results.get(timeout=TIMEOUT)
        except queue.Empty:
            return None
        finally:
            process.terminate()
            try:
                process.wait(10)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
            server.shutdown()


def main(arguments):
    """Check the page; return the exit code."""
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--page", default=str(PAGE))
    parser.add_argument("--browser")
    parser.add_argument("--build", choices=("wasm", "js"))
    parser.add_argument("--save")
    options = parser.parse_args(arguments)
    browser = options.browser or next(filter(None, map(shutil.which, BROWSERS)), None)
    if browser is None or not Path(options.page, "index.html").is_file():
        print("No browser found" if browser is None else f"No page in {options.page}: ./web/gradlew -p web webPage")
        return 2
    failed = False
    for name in development_files(options.page):
        print(f"{name} is a development file")
        failed = True
    for build in [options.build] if options.build else ["wasm", "js"]:
        result = run(browser, options.page, build)
        problems = judge(result)
        if result is not None:
            print(f"{build}: started in {result['seconds']:.1f} s, {result['colors']} colors, "
                  f"{result['music']} buffers of music, {result['frames']} frames in the first stage, "
                  f"{len(result['errors'])} error(s)")
            if options.save:
                Path(options.save).mkdir(parents=True, exist_ok=True)
                Path(options.save, build + ".png").write_bytes(base64.b64decode(result["picture"]))
        for problem in problems:
            print(f"{build}: {problem}")
        failed = failed or bool(problems)
    print("FAILED" if failed else "OK")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
