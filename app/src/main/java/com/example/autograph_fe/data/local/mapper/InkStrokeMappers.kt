package com.example.autograph_fe.data.local.mapper

import com.example.autograph_fe.data.local.entity.InkStrokeEntity
import com.example.autograph_fe.data.model.ColorHex
import com.example.autograph_fe.data.model.InkStroke
import com.example.autograph_fe.data.model.PointsCodec

/** Database row -> screen model. A broken points value becomes an empty stroke instead of a crash. */
fun InkStrokeEntity.toInkStroke(): InkStroke = InkStroke(
    id = id,
    noteId = noteId,
    tool = tool,
    color = runCatching { ColorHex.fromHex(color) }.getOrDefault(0xFF000000.toInt()),
    width = width,
    points = runCatching { PointsCodec.decode(points) }.getOrDefault(FloatArray(0)),
    zIndex = zIndex,
)
