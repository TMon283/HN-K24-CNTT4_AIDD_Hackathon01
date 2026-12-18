package com.homenest.dto;

import com.fasterxml.jackson.databind.JsonNode;

/** targetRoomId is kept as the raw JSON token so the service can require a JSON integer (no Jackson coercion of "3" or 3.5). */
public class ChangeRoomRequest {
  private JsonNode targetRoomId;

  public JsonNode getTargetRoomId() { return targetRoomId; }
  public void setTargetRoomId(JsonNode targetRoomId) { this.targetRoomId = targetRoomId; }
}
