package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.paginators.QueryIterable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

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
        Map<String, AttributeValue> map = new HashMap<>();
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

    //helper for get()
    private ShipmentItem toShipment(Map<String, AttributeValue> map) {
        return new ShipmentItem(
                map.get("shipmentRef").s(),
                map.get("manifestNo").s(),
                map.get("carrierId").s(),
                LocalDate.parse(map.get("dispatchDate").s()),
                Instant.parse(map.get("registeredAt").s()),
                ShipmentState.valueOf(map.get("state").s()),
                Integer.parseInt(map.get("parcelCount").n()),
                new BigDecimal(map.get("totalCharge").n()),
                map.get("manifestKey").s()
        );
    }

    @Override
    public void put(ShipmentItem item) {
        dynamo.putItem(PutItemRequest
                        .builder()
                        .tableName(table)
                        .item(toAttributes(item))
                        .build()
        );
    }

    @Override
    public Optional<ShipmentItem> get(String shipmentRef) {
        Map<String, AttributeValue> shipmentKey = new HashMap<>();
        shipmentKey.put("shipmentRef", AttributeValue.builder().s(shipmentRef).build());
        GetItemRequest request = GetItemRequest
                        .builder()
                        .tableName(table)
                        .key(shipmentKey)
                        .build();
        GetItemResponse response = dynamo.getItem(request);
        if (response.hasItem()) {
            return Optional.of(toShipment(response.item()));
        }
        return Optional.empty();
    }

    @Override
    public boolean manifestExists(String manifestNo) {
        Map<String, AttributeValue> values = new HashMap<>();
        values.put(":m", AttributeValue.builder().s(manifestNo).build());
        QueryRequest request = QueryRequest.builder()
                .tableName(table)
                .indexName(MANIFEST_INDEX)
                .keyConditionExpression("manifestNo = :m")
                .expressionAttributeValues(values)
                .limit(1)
                .build();
        QueryResponse response = dynamo.query(request);
        return response.count() > 0;
    }

    @Override
    public List<ShipmentItem> listByCarrier(String carrierId) {
        Map<String, AttributeValue> values = new HashMap<>();
        values.put(":c", AttributeValue.builder().s(carrierId).build());
        QueryRequest request = QueryRequest.builder()
                .tableName(table)
                .indexName(CARRIER_DISPATCH_INDEX)
                .keyConditionExpression("carrierId = :c")
                .expressionAttributeValues(values)
                .scanIndexForward(true)
                .build();
        QueryIterable pages = dynamo.queryPaginator(request);
        List<ShipmentItem> list = new ArrayList<>();

        for(QueryResponse page : pages) {
            for(Map<String, AttributeValue> item : page.items()) {
                list.add(toShipment(item));
            }
        }
        return list;
    }

    @Override
    public void remove(String shipmentRef) {
        Map<String, AttributeValue> shipmentKey = new HashMap<>();
        shipmentKey.put("shipmentRef", AttributeValue.builder().s(shipmentRef).build());
        DeleteItemRequest request = DeleteItemRequest.builder()
                .tableName(table)
                .key(shipmentKey)
                .build();
        dynamo.deleteItem(request);
    }
}
