Member 4 handoff notes

This folder is based on the uploaded online-order-management.zip.
Member 4 files in this working copy:
- service/OrderLifecycleService.java
- controller/OrderLifecycleController.java
- dto/OrderStatusUpdateRequest.java
- service/OrderLifecycleServiceTest.java
- controller/OrderLifecycleControllerTest.java

Important integration dependencies:
- OrderRepository.findByIdForUpdate(Long) must return Optional<Order>.
- ProductRepository.findByIdForUpdate(Long) must return Optional<Product>.
- Order must expose getStatus(), setStatus(), getItems(), and the shared response mapping expected by OrderQueryService.
- OrderItem must expose getProduct() and getQuantity().
- Product must expose getId(), getStockQuantity(), and setStockQuantity(Integer).
- OrderQueryService.toResponse(Order) must be implemented by the order-management owner.
- ConflictException and ResourceNotFoundException must be supplied by the shared exception implementation.

The uploaded workspace contains placeholder files for several other members modules. They have intentionally not been invented or overwritten here. The current data.sql seeds only products because the Customer/Order/OrderItem mappings are placeholders in this uploaded working tree.

Verification status: no successful Maven build/test/coverage result is claimed. Run the Maven commands after the shared modules are merged.
