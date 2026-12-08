package stock.order.matching.engine.user_service.dtos;

import jakarta.validation.constraints.NotNull;
import stock.order.matching.engine.user_service.models.enums.Roles;

public record ChangeRoleRequest(@NotNull Roles role) {
}