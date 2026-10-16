package io.github.supermonster003.autojs6.plugin.yolo.ncnn.tool

/**
 * The catalog this plugin returns from `IPluginToolProvider.getCatalog` (AutoJs6 plugin tool contract v1, MCP Server
 * roadmap P12): the short name `yolo` and one read-only tool, `detect`, which AutoJs6 lists as `yolo_detect`. The model
 * is a directory parameter (roadmap D49): AutoJs6 hands over its three files, since no model ships with the plugin.
 */
internal object YoloToolCatalog {

    const val SHORT_NAME = "yolo"
    const val TOOL_DETECT = "detect"
    const val TIMEOUT_MS = 120_000L

    const val MANIFEST_FILE = "model.json"
    const val PARAM_FILE = "model.ncnn.param"
    const val BIN_FILE = "model.ncnn.bin"

    const val DEFAULT_CONFIDENCE = 0.25
    const val DEFAULT_IOU_THRESHOLD = 0.45
    const val DEFAULT_MAX_DETECTIONS = 100
    const val MAX_DETECTIONS = 400
    const val MAX_LABELS = 256

    val JSON: String = """{
  "shortName": "$SHORT_NAME",
  "tools": [
    {
      "name": "$TOOL_DETECT",
      "title": "Detect objects (YOLO)",
      "description": "Finds objects in an image or on the screen with an Ultralytics YOLO11 detect model in NCNN format, offline on the phone. The model is a directory in the AutoJs6 working directory holding $MANIFEST_FILE (YOLO NCNN Model Manifest v1), $PARAM_FILE and $BIN_FILE, for example a model exported with `yolo export format=ncnn imgsz=640` and described with the plugin's manifest tool; no model ships with the plugin, and what it can find depends on the labels of that model. Returns each detection with its label, class id, confidence and bounds in image pixels, highest confidence first. The first call with a model loads it (up to seconds for large models); later calls with the same files reuse it.",
      "inputSchema": {
        "type": "object",
        "properties": {
          "image": {"type": "string", "x-autojs6-type": "image", "description": "The image to search."},
          "model": {"type": "string", "x-autojs6-type": "directory", "x-autojs6-files": ["$MANIFEST_FILE", "$PARAM_FILE", "$BIN_FILE"], "description": "The model directory, for example models/yolo11n."},
          "confidence": {"type": "number", "minimum": 0, "maximum": 1, "default": $DEFAULT_CONFIDENCE, "description": "Minimum confidence of a detection."},
          "iouThreshold": {"type": "number", "minimum": 0, "maximum": 1, "default": $DEFAULT_IOU_THRESHOLD, "description": "Overlap (IoU) above which boxes of one class are merged."},
          "maxDetections": {"type": "integer", "minimum": 1, "maximum": $MAX_DETECTIONS, "default": $DEFAULT_MAX_DETECTIONS, "description": "At most this many detections."},
          "labels": {"type": "array", "items": {"type": "string", "minLength": 1, "maxLength": 256}, "minItems": 1, "maxItems": $MAX_LABELS, "description": "Only keep detections with one of these labels of the model."}
        },
        "required": ["image", "model"],
        "additionalProperties": false
      },
      "outputSchema": {
        "type": "object",
        "properties": {
          "image": {"type": "object", "properties": {"width": {"type": "integer"}, "height": {"type": "integer"}}, "required": ["width", "height"], "additionalProperties": false},
          "count": {"type": "integer"},
          "detections": {
            "type": "array",
            "items": {
              "type": "object",
              "properties": {
                "label": {"type": "string"},
                "classId": {"type": "integer"},
                "confidence": {"type": "number"},
                "bounds": {"type": "object", "properties": {"left": {"type": "number"}, "top": {"type": "number"}, "right": {"type": "number"}, "bottom": {"type": "number"}}, "required": ["left", "top", "right", "bottom"], "additionalProperties": false}
              },
              "required": ["label", "classId", "confidence", "bounds"],
              "additionalProperties": false
            }
          },
          "model": {"type": "object", "properties": {"labels": {"type": "integer"}, "inputWidth": {"type": "integer"}, "inputHeight": {"type": "integer"}, "cached": {"type": "boolean"}, "loadMs": {"type": "integer"}}, "required": ["labels", "inputWidth", "inputHeight", "cached", "loadMs"], "additionalProperties": false},
          "inferenceMs": {"type": "integer"}
        },
        "required": ["image", "count", "detections", "model", "inferenceMs"],
        "additionalProperties": false
      },
      "risk": "readonly",
      "timeoutMs": $TIMEOUT_MS,
      "maxConcurrency": 1
    }
  ]
}"""

    /** The short text of a result: the count, then up to [MAX_TEXT_LINES] detections. */
    fun summary(detections: List<Triple<String, Double, DoubleArray>>): String = buildString {
        append(detections.size).append(if (detections.size == 1) " detection" else " detections")
        detections.take(MAX_TEXT_LINES).forEach { (label, confidence, bounds) ->
            append('\n').append(label).append(' ').append(String.format(java.util.Locale.ROOT, "%.2f", confidence))
            append(" [").append(bounds.joinToString(", ") { Math.round(it).toString() }).append(']')
        }
        if (detections.size > MAX_TEXT_LINES) append("\n...")
    }

    const val MAX_TEXT_LINES = 20
}
