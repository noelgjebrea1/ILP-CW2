package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.model.ShipmentItem;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DynamoDB implementation of {@link ShipmentRepository}. The table and both GSIs are pre-created by
 * the environment; never create them here. Use {@code GetItem} and {@code Query} only — no
 * {@code Scan}.
 *
 * <ul>
 *   <li>partition key {@code shipmentRef};</li>
 *   <li>{@code manifest-index}: partition key {@code manifestNo} (duplicate check);</li>
 *   <li>{@code carrier-dispatch-index}: partition key {@code carrierId}, sort key {@code dispatchDate}.</li>
 * </ul>
 *
 * <p>TODO (student): implement the five methods — see CW2 spec §4.2 and Appendix D.
 */
@Repository
@Profile("!inmemory")
public class DynamoShipmentRepository implements ShipmentRepository {

    static final String MANIFEST_INDEX = "manifest-index";
    static final String CARRIER_DISPATCH_INDEX = "carrier-dispatch-index";

    private final DynamoDbClient dynamo;
    private final String table;

    public DynamoShipmentRepository(DynamoDbClient dynamo, DispatchProperties properties) {
        this.dynamo = dynamo;
        this.table = properties.shipments().table();
    }

    //helper for put()
    private Map<String, AttributeValue> toAttributes(ShipmentItem item) {
        Map<String, AttributeValue> map = new HashMap<String, AttributeValue>();
        map.put("shipmentRef", AttributeValue.builder().s(item.shipmentRef()).build());
        map.put("manifestNo", AttributeValue.builder().s(item.manifestNo()).build());
        map.put("carrierId", AttributeValue.builder().s(item.carrierId()).build());
        map.put("dispatchDate", AttributeValue.builder().s(item.dispatchDate().toString()).build());
        map.put("registeredAt", AttributeValue.builder().s(item.registeredAt().toString()).build());
        map.put("state", AttributeValue.builder().s(item.state().name()).build());
        map.put("parcelCount", AttributeValue.builder().n(String.valueOf(item.parcelCount())).build());
        map.put("totalCharge", AttributeValue.builder().n(item.totalCharge().toPlainString()).build());
        map.put("manifestKey", AttributeValue.builder().s(item.manifestKey()).build());
        return map;
    }

    @Override
    public void put(ShipmentItem item) {
        dynamo.putItem(
                PutItemRequest.builder()
                        .tableName(table)
                        .item(toAttributes(item))
                        .build()
        );
    }

    @Override
    public Optional<ShipmentItem> get(String shipmentRef) {
        // TODO: implement (GetItem)
        throw new UnsupportedOperationException("TODO: implement DynamoShipmentRepository.get");
    }

    @Override
    public boolean manifestExists(String manifestNo) {
        // TODO: implement (Query on manifest-index)
        throw new UnsupportedOperationException("TODO: implement DynamoShipmentRepository.manifestExists");
    }

    @Override
    public List<ShipmentItem> listByCarrier(String carrierId) {
        // TODO: implement (Query on carrier-dispatch-index, oldest dispatchDate first)
        throw new UnsupportedOperationException("TODO: implement DynamoShipmentRepository.listByCarrier");
    }

    @Override
    public void remove(String shipmentRef) {
        // TODO: implement (DeleteItem)
        throw new UnsupportedOperationException("TODO: implement DynamoShipmentRepository.remove");
    }
}
