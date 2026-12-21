# Tool 06 scene log (Camera 63)

Main Cam recognition records a clean original and a separately encoded recognition copy. When Tool 06 is enabled, the copy draws detection boxes, saved reference names, visible per-frame counts, approximate unique appearances, and observable movement and frame-centre crossing events. The live Tool 06 readout shows the current scene event.

The event tracker matches adjacent detector boxes by category and proximity. It resets after a backwards export timestamp and discards subjects absent for 1.8 seconds. Counts are approximate, especially after occlusion or when similar objects cross. All reported events are observations, never claims of identity, intent, theft, speech, stock transfer or construction quality. A future stock workflow needs an operator-defined counting line, trained stock classes and verified direction before asserting loaded or unloaded quantities.
