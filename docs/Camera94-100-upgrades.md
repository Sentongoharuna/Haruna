# DU Camera · 100 proposed stability and design upgrades

The requested default is clear rings over a lightly dimmed live camera. This is a plan, not a list of completed features.

## Opening DU

1. Start with clear rings and a fixed 20% dim over the live preview.
2. Show a matching dark surface while the camera starts.
3. Apply the selected appearance before the first frame of controls.
4. Remove the obsolete camera version from the opening screen.
5. Start the main camera once per launch.
6. Ignore permission callbacks unrelated to camera startup.
7. Delay brief “Starting camera” messages to prevent flicker.
8. Preserve the selected look during momentary camera interruptions.
9. Keep the same rings when returning from a picture selection.
10. Offer one action to restore the clear default.

## Stable controls

11. Keep the centre of every default card transparent.
12. Keep the spaces between controls clear.
13. Give each control a single outline.
14. Keep the outline colour steady when live readings change.
15. Keep theme colours independent of the scene.
16. Stop competing layout styles from painting over camera controls.
17. Apply updated styles before the next frame is drawn.
18. Suppress decorative flashing while handling the camera.
19. Keep recording, permission and safety warnings visible.
20. Preserve custom colours when switching to the default.

## Choosing a look

21. Provide separate Default and Custom appearance modes.
22. Preview changes before saving them.
23. Add Apply and Cancel to the whole appearance editor.
24. Undo the last style change.
25. Redo an undone change.
26. Store several named looks.
27. Duplicate an existing look.
28. Rename a saved look.
29. Export appearance settings without account data.
30. Validate imported looks before applying them.

## Rings and buttons

31. Show a miniature preview beside each named control.
32. Highlight the control being edited in its original position.
33. Distinguish a single control from a group in the picker.
34. Let users filter the list to edited controls.
35. Put Ring only beside the colour selector.
36. Offer finer ring thickness adjustments.
37. Add a continuous corner-radius slider.
38. Choose separate colours for pressed and resting states.
39. Apply one style to selected controls in a single action.
40. Restore one control without resetting the page.

## Colour tools

41. Show recent colours across the app.
42. Pin favourite colour swatches.
43. Name swatches for reuse.
44. Add numeric red, green and blue fields.
45. Add numeric hue, saturation and brightness fields.
46. Copy the current hex value.
47. Paste a hex value with validation.
48. Show the original and proposed colour side by side.
49. Show the result over both dark and bright backgrounds.
50. Warn about low contrast without changing a colour automatically.

## Matching a picture

51. Magnify the pixel under the finger.
52. Zoom into small details.
53. Pan without changing the selected colour.
54. Switch between a single pixel and an averaged area.
55. Extract a palette of dominant colours.
56. Save multiple colours from a single image.
57. Use an exact full-resolution region for fine sampling.
58. Preserve the previous colour if the image cannot be read.
59. Handle rotated and mirrored photographs consistently.
60. Restore the editor position after returning from Gallery.

## Workflow and Cinematic

61. Keep Workflow at the same scroll position after an adjustment.
62. Keep the active stage selected after returning from a tool.
63. Reserve space for changing figures so neighbouring controls stay still.
64. Fix the width of timers and exposure values.
65. Let the user pause nonessential live readings.
66. Keep the active Cinematic tab when editing a ring.
67. Keep camera settings in place while changing lenses.
68. Add a fixed compact control layout.
69. Add a larger, easier-to-tap control layout.
70. Keep the shutter and recording indicator clear of floating menus.

## Samsung and Fold layouts

71. Keep the same appearance when unfolding.
72. Preserve unfinished edits when folding.
73. Place important controls away from the hinge.
74. Keep menus clear of the camera cutout.
75. Keep the confirmation button visible above the keyboard.
76. Support one-handed control placement on either side.
77. Maintain readable labels with large system fonts.
78. Give small buttons larger touch targets.
79. Announce colours and strengths through TalkBack.
80. Respect the system’s reduced-motion setting.

## Performance and recovery

81. Pause settings previews when DU goes into the background.
82. Keep the chosen style while the phone cools.
83. Prevent repeated camera restart attempts during prolonged overheating.
84. Show a steady message when another app is using the camera.
85. Provide a manual camera retry without resetting the look.
86. Stop refreshing controls hidden behind a settings panel.
87. Reuse unchanged outlines to reduce redraw work.
88. Limit image decoding memory when sampling large pictures.
89. Recover safely from an invalid saved colour.
90. Provide a startup recovery option that preserves photos and videos.

## Verification before release

91. Test opening DU through the installed app icon.
92. Repeat cold starts and record time to first preview.
93. Measure unwanted colour changes while the phone is stationary.
94. Test settings changes across multiple live refresh cycles.
95. Test returning from Gallery after picking and cancelling.
96. Test camera permission denial and later approval.
97. Test calls interrupting and releasing the camera.
98. Test folding, unfolding and rotation on physical Samsung phones.
99. Check that interface tint never changes saved video.
100. Publish the results, screenshots and verified download links with each release.
