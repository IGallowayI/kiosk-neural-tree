# Neural Tree voice skin for Kiosk Satellite

A voice skin for [Kiosk Satellite](https://kiosksatellite.com/): a tree of light, and a bird that knows who is talking.

![The skin answering a question](assets/voice-skin.png)

On one side stands a tree whose trunk and branches are links and nodes. Pulses fire along them all the time,
a few at rest, each running the whole way between the root and a leaf with a fading tail. From every leaf hangs a fine
strand of light that sways, and each pulse runs on down its strand as a falling drop. Motes drift up through the
air around it.

- **Listening:** your voice comes in at the leaves and runs down the branches to the roots.
- **Thinking:** synapses fire through the branches in a storm, each pulse running from the root to a leaf.
- **Speaking:** the answer rises from the roots and out through the crown.

On the other side is the conversation: what you said, the answer as it arrives, and the actions that were taken.

It draws both overlay modes, full screen and docked, in light and dark, and follows Voice Satellite's
Appearance settings: Theme, Text size and Reactive activity bar. The backdrop stays nearly opaque unless you
turn off **Solid backdrop** in the plugin's settings, after which it follows Background too. It is designed
for landscape screens.

## Who is speaking

Choose a Home Assistant sensor whose state is the recognised speaker's name, for example the kiosk's own
Speaker sensor from Voice Match. The skin can then show the speaker's name under the tree, and two people can
each have a bird:

- **An owl for** one person. She flies in and perches on the low branch when that person is recognised, and
  the tree turns a warm colour.
- **A raven for** another. He does the same, and the tree stays its cool blue.

Each bird tilts its head while the assistant thinks and leaves when the turn is over. Anyone else recognised
gets the tree alone, and anyone unrecognised is shown as a guest in grey.

## Seasonal touches

From 25 November to 1 January the tree dresses for Christmas: gentle snowfall, the firing turns red, green and
gold and a star sits at the top. Set **Seasonal touches** to Off to keep it plain, or to Christmas to have it all
year.

## Install

In Kiosk Satellite, open **Settings > Plugin Manager > Add plugin** and enter this repository's address. Review
it, choose **Trust and install**, then enable it. Pick **Neural Tree** under **Voice Satellite > Appearance**
for the assistant that should use it.

## What it can access

The plugin declares `overlay`, `host.read`, `voice.skin` and `voice.text`. It reads the voice turn's state,
level and text from Kiosk Satellite and, if you choose one, the state of a single Home Assistant sensor. It
changes nothing in Home Assistant, makes no network connections of its own and stores nothing.

Kiosk Satellite plugins are not sandboxed, so read the source before you trust any plugin, this one included.
It is three short files under `src/`.

The motion measures the voice against its own recent loudest level, so a quiet microphone still lights the
tree. Turn on **Reactive activity bar** in Voice Satellite, or nothing moves with the voice.

## Building

`python3 tools/build.py` with JDK 17 or newer and an Android SDK. Pushes build a test ZIP through GitHub
Actions, and publishing a release attaches the installable package.

## Licence

Apache-2.0. The `sdk/` and `tools/` folders come from the
[Kiosk Satellite plugin template](https://github.com/jxlarrea/kiosk-satellite-plugins), also Apache-2.0.
