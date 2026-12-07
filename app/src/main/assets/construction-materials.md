# Construction recognition model

Tool 06 uses this model when Construction is selected. Each camera or decoded video frame is resized in display orientation. A 28-tree forest classifies 6-pixel cells using multiscale color and oriented contrast. Rectangles show contiguous visible material regions. The output classes are timber formwork and upright rebar cages.

The parameters were fitted from marked regions in 13 frames from two operator-supplied site videos, procedural timber and rebar patterns, and background examples including concrete, clay blocks, people, cars and flat colored surfaces. Only learned parameters ship in the app. The Android export regression uses newly generated patterns. The material option runs locally and does not require a network connection.

These two recordings do not establish accuracy at other sites. Camera shake, thin or distant rods, lighting changes and other objects with similar textures can produce missed or incorrect marks. Boxes locate material regions and do not count parts or assess construction quality.
