# Natural voice

When a notification has `"speak": true`, the TV reads the title and message aloud. By default it
uses the text-to-speech engine that ships with the TV, and on many sets, CHiQ included, that engine
sounds flat and robotic. Nothing in TibeePost can fix that voice; it is the only one the TV has.

The fix is to let another machine on your network do the talking. Point TibeePost at a **speech
server** and the TV fetches a natural-sounding recording of each message from it and plays that
instead. Nothing leaves your LAN, nothing costs money, and `speak: true` in the API stays exactly
the same.

## Run Piper on your network

[Piper](https://github.com/OHF-Voice/piper1-gpl) is a free, offline neural text-to-speech engine
with dozens of voices. It runs on a Raspberry Pi 4, a NAS, or any always-on PC. Three commands:

```sh
python3 -m pip install "piper-tts[http]"
python3 -m piper.download_voices en_US-lessac-medium
python3 -m piper.http_server -m en_US-lessac-medium
```

The server listens on port `5000`. Prove it works from another terminal:

```sh
curl -X POST -H 'Content-Type: application/json' \
  -d '{"text": "Dinner is ready."}' -o test.wav http://localhost:5000/synthesize
```

Play `test.wav`. If it sounds good, that is exactly what the TV will say.

Pick a different voice from the [Piper voice samples](https://rhasspy.github.io/piper-samples/),
download it with `piper.download_voices`, and pass its name to `-m`. Voices ending in `-high` sound
best but need a faster machine; `-medium` is fine on a Pi 4.

::: tip Keep it running
On Linux, a user systemd unit restarts Piper after a reboot:

```ini
[Unit]
Description=Piper speech server

[Service]
ExecStart=/usr/bin/python3 -m piper.http_server -m en_US-lessac-medium --host 0.0.0.0
Restart=on-failure

[Install]
WantedBy=default.target
```

Save it as `~/.config/systemd/user/piper.service`, then run `systemctl --user enable --now piper`
and `loginctl enable-linger $USER` so it also runs while you are logged out.
:::

Piper binds to `localhost` unless you pass `--host 0.0.0.0`; the TV needs the latter.

## Point the TV at it

1. On the TV, open TibeePost and go to the **Sound** tab.
2. Select **Speech server** and press OK. Type the address of the machine running Piper, for
   example `192.168.1.10:5000`, and choose **Save**.
3. Select **Test voice** and press OK. The TV fetches a sample sentence from the server and speaks
   it. The row reports "Speaking through the server" on success.

From then on every notification with `speak: true` uses that voice. Send one to hear it:

```sh
curl -X POST http://TV_IP:8090/notify \
  -H 'Content-Type: application/json' \
  -d '{"title": "Kitchen", "message": "Dinner is ready", "speak": true}'
```

Give the Piper machine a fixed IP address or a DHCP reservation so the setting keeps working.

## What the TV sends

For a plain `host:port` the TV posts JSON to Piper's endpoint and plays whatever audio comes back:

```
POST http://host:port/synthesize
Content-Type: application/json

{"text": "Kitchen. Dinner is ready"}
```

Any server that accepts that request and answers with a WAV or MP3 body works, not only Piper. A
full URL with a path, for example `http://pi:8000/api/tts`, is posted to as is.

For servers that take the text in the query string instead, write the URL with a `{text}`
placeholder and the TV performs a GET with the message URL-encoded in its place:

```
http://192.168.1.10:5000/?text={text}
```

Responses are capped at 5 MB and 8 seconds. The audio plays through the TV's notification stream at
the same volume as the chime.

## When the server is down

If the speech server does not answer, refuses the request, or times out, the TV falls back to its
own voice for that notification so nothing is silently dropped. **Test voice** reports "Server
unreachable, using the TV's own voice instead" in that case. Check that Piper is running, that it
was started with `--host 0.0.0.0`, and that the TV and the server are on the same network.

To go back to the TV voice permanently, open **Speech server** and choose **Clear**.
