package com.example.library.common.web;

import com.example.library.common.error.InvalidPatchException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Applique un JSON Merge Patch (RFC 7396) sur une représentation, puis la valide.
 *
 * <p>Principe : la ressource courante est convertie en DTO de mise à jour, le patch est fusionné
 * dessus, puis le résultat est validé exactement comme le corps d'un PUT. Ainsi PATCH et PUT
 * partagent les mêmes règles. Dans un merge patch, {@code null} signifie « supprimer la valeur » et
 * un champ absent signifie « ne pas toucher ».
 */
@Component
public class JsonMergePatcher {

  private final ObjectMapper objectMapper;
  private final Validator validator;

  public JsonMergePatcher(ObjectMapper objectMapper, Validator validator) {
    this.objectMapper = objectMapper;
    this.validator = validator;
  }

  public <T> T apply(T current, JsonNode patch, Class<T> type) {
    if (!patch.isObject()) {
      throw new InvalidPatchException("A merge patch document must be a JSON object");
    }
    JsonNode merged = merge(objectMapper.valueToTree(current), patch);
    T result;
    try {
      result = objectMapper.treeToValue(merged, type);
    } catch (JacksonException e) {
      throw new InvalidPatchException("The patch contains a value of the wrong type");
    }
    Set<ConstraintViolation<T>> violations = validator.validate(result);
    if (!violations.isEmpty()) {
      throw new ConstraintViolationException(violations);
    }
    return result;
  }

  /** Algorithme MergePatch de la RFC 7396, section 2. */
  private JsonNode merge(JsonNode target, JsonNode patch) {
    if (!patch.isObject()) {
      return patch.deepCopy();
    }
    ObjectNode result =
        target != null && target.isObject()
            ? ((ObjectNode) target).deepCopy()
            : objectMapper.createObjectNode();
    for (Map.Entry<String, JsonNode> entry : patch.properties()) {
      if (entry.getValue().isNull()) {
        result.remove(entry.getKey());
      } else {
        result.set(entry.getKey(), merge(result.get(entry.getKey()), entry.getValue()));
      }
    }
    return result;
  }
}
