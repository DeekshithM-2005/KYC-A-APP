// SPDX-License-Identifier: MIT
pragma solidity ^0.8.24;

import "@openzeppelin/contracts/access/AccessControl.sol";

/**
 * @title AuditTrail
 * @notice Append-only immutable ledger recording security audit events for BlockID identity operations.
 * @dev Contains only non-PII operational events, timestamps, and cryptographic transaction references.
 */
contract AuditTrail is AccessControl {

    bytes32 public constant RECORDER_ROLE = keccak256("RECORDER_ROLE");

    struct AuditEvent {
        uint256 eventId;
        address actor;
        string recordId;
        string eventType;
        uint256 timestamp;
        string txReference;
    }

    AuditEvent[] private _auditEvents;

    // Mapping: recordId => array of event indices
    mapping(string => uint256[]) private _recordEventIndices;

    // Mapping: actor => array of event indices
    mapping(address => uint256[]) private _actorEventIndices;

    // --- Events ---
    event AuditEventRecorded(
        uint256 indexed eventId,
        address indexed actor,
        string recordId,
        string eventType,
        uint256 timestamp
    );

    // --- Custom Errors ---
    error EmptyEventType();
    error EventNotFound(uint256 eventId);

    /**
     * @notice Initializes contract and sets initial recorder and admin.
     */
    constructor(address initialAdmin) {
        address admin = initialAdmin != address(0) ? initialAdmin : msg.sender;
        _grantRole(DEFAULT_ADMIN_ROLE, admin);
        _grantRole(RECORDER_ROLE, admin);
    }

    /**
     * @notice Records an audit event on the append-only ledger.
     * @param recordId Associated KYC submission or permission record ID.
     * @param eventType Identifier of the operation (e.g. KYC_REGISTERED, ACCESS_GRANTED).
     * @param txReference Optional external or transaction reference.
     * @return eventId Unique sequential event identifier.
     */
    function recordAuditEvent(
        string calldata recordId,
        string calldata eventType,
        string calldata txReference
    ) external returns (uint256 eventId) {
        if (bytes(eventType).length == 0) revert EmptyEventType();

        eventId = _auditEvents.length;

        AuditEvent memory newEvent = AuditEvent({
            eventId: eventId,
            actor: msg.sender,
            recordId: recordId,
            eventType: eventType,
            timestamp: block.timestamp,
            txReference: txReference
        });

        _auditEvents.push(newEvent);
        _recordEventIndices[recordId].push(eventId);
        _actorEventIndices[msg.sender].push(eventId);

        emit AuditEventRecorded(
            eventId,
            msg.sender,
            recordId,
            eventType,
            block.timestamp
        );
    }

    /**
     * @notice Retrieves an audit event by its unique sequential ID.
     */
    function getAuditEvent(uint256 eventId) external view returns (AuditEvent memory) {
        if (eventId >= _auditEvents.length) revert EventNotFound(eventId);
        return _auditEvents[eventId];
    }

    /**
     * @notice Retrieves all audit events associated with a specific record ID.
     */
    function getAuditEventsByRecord(
        string calldata recordId
    ) external view returns (AuditEvent[] memory) {
        uint256[] storage indices = _recordEventIndices[recordId];
        uint256 count = indices.length;
        AuditEvent[] memory events = new AuditEvent[](count);

        for (uint256 i = 0; i < count; i++) {
            events[i] = _auditEvents[indices[i]];
        }

        return events;
    }

    /**
     * @notice Returns the total count of audit events recorded.
     */
    function getTotalEventCount() external view returns (uint256) {
        return _auditEvents.length;
    }
}
