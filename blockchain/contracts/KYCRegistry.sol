// SPDX-License-Identifier: MIT
pragma solidity ^0.8.24;

import "@openzeppelin/contracts/access/AccessControl.sol";

/**
 * @title KYCRegistry
 * @notice Immutable blockchain registry storing cryptographic proofs of identity document verification.
 * @dev Stores only non-PII verification metadata (SHA-256 hash, IPFS CID, timestamp, status).
 * Raw documents and personal identifiers are NEVER stored on-chain.
 */
contract KYCRegistry is AccessControl {

    bytes32 public constant VERIFIER_ROLE = keccak256("VERIFIER_ROLE");
    bytes32 public constant AUDITOR_ROLE = keccak256("AUDITOR_ROLE");

    enum KYCStatus {
        DRAFT,
        PROCESSING,
        PENDING_REVIEW,
        VERIFIED,
        REJECTED,
        REVOKED
    }

    struct KYCRecord {
        string recordId;
        address owner;
        bytes32 documentHash;
        string ipfsCid;
        uint256 timestamp;
        KYCStatus status;
        uint256 version;
    }

    // Mapping: recordId => KYCRecord
    mapping(string => KYCRecord) private _records;
    
    // Mapping: owner => list of recordIds
    mapping(address => string[]) private _ownerRecords;
    
    // Mapping: recordId => exists
    mapping(string => bool) private _recordExists;

    // Total records count
    uint256 public totalRecordsCount;

    // --- Events ---
    event KYCRegistered(
        string indexed recordId,
        address indexed owner,
        bytes32 documentHash,
        string ipfsCid,
        uint256 timestamp
    );

    event KYCStatusUpdated(
        string indexed recordId,
        KYCStatus previousStatus,
        KYCStatus newStatus,
        address indexed updatedBy,
        string reason,
        uint256 timestamp
    );

    event KYCRevoked(
        string indexed recordId,
        address indexed revokedBy,
        string reason,
        uint256 timestamp
    );

    // --- Custom Errors ---
    error AlreadyRegistered(string recordId);
    error RecordNotFound(string recordId);
    error InvalidHash();
    error InvalidCID();
    error UnauthorizedCaller(address caller);
    error InvalidStateTransition(KYCStatus from, KYCStatus to);
    error EmptyRecordId();

    /**
     * @notice Initializes contract and sets msg.sender as DEFAULT_ADMIN_ROLE and initial VERIFIER_ROLE.
     */
    constructor(address initialAdmin) {
        address admin = initialAdmin != address(0) ? initialAdmin : msg.sender;
        _grantRole(DEFAULT_ADMIN_ROLE, admin);
        _grantRole(VERIFIER_ROLE, admin);
        _grantRole(AUDITOR_ROLE, admin);
    }

    /**
     * @notice Registers a new KYC record with SHA-256 document hash and IPFS CID.
     * @param recordId Unique submission or document ID.
     * @param documentHash SHA-256 hash of the canonical plaintext document.
     * @param ipfsCid Decentralized IPFS CID storing the AES-256-GCM encrypted payload.
     */
    function registerKYC(
        string calldata recordId,
        bytes32 documentHash,
        string calldata ipfsCid
    ) external {
        if (bytes(recordId).length == 0) revert EmptyRecordId();
        if (_recordExists[recordId]) revert AlreadyRegistered(recordId);
        if (documentHash == bytes32(0)) revert InvalidHash();
        if (bytes(ipfsCid).length == 0) revert InvalidCID();

        KYCRecord memory newRecord = KYCRecord({
            recordId: recordId,
            owner: msg.sender,
            documentHash: documentHash,
            ipfsCid: ipfsCid,
            timestamp: block.timestamp,
            status: KYCStatus.PROCESSING,
            version: 1
        });

        _records[recordId] = newRecord;
        _recordExists[recordId] = true;
        _ownerRecords[msg.sender].push(recordId);
        totalRecordsCount++;

        emit KYCRegistered(
            recordId,
            msg.sender,
            documentHash,
            ipfsCid,
            block.timestamp
        );
    }

    /**
     * @notice Updates the verification status of an existing KYC record.
     * @dev Only accounts with VERIFIER_ROLE or DEFAULT_ADMIN_ROLE can execute status transitions.
     * Arbitrary users CANNOT mark their own documents as VERIFIED.
     */
    function updateKYCStatus(
        string calldata recordId,
        KYCStatus newStatus,
        string calldata reason
    ) external onlyRole(VERIFIER_ROLE) {
        if (!_recordExists[recordId]) revert RecordNotFound(recordId);

        KYCRecord storage record = _records[recordId];
        KYCStatus previousStatus = record.status;

        if (previousStatus == KYCStatus.REVOKED) {
            revert InvalidStateTransition(previousStatus, newStatus);
        }

        record.status = newStatus;
        record.version += 1;

        emit KYCStatusUpdated(
            recordId,
            previousStatus,
            newStatus,
            msg.sender,
            reason,
            block.timestamp
        );
    }

    /**
     * @notice Revokes a KYC verification record.
     * @dev Callable by the record owner or an authorized administrator.
     */
    function revokeKYC(
        string calldata recordId,
        string calldata reason
    ) external {
        if (!_recordExists[recordId]) revert RecordNotFound(recordId);

        KYCRecord storage record = _records[recordId];
        if (record.owner != msg.sender && !hasRole(DEFAULT_ADMIN_ROLE, msg.sender)) {
            revert UnauthorizedCaller(msg.sender);
        }

        record.status = KYCStatus.REVOKED;
        record.version += 1;

        emit KYCRevoked(recordId, msg.sender, reason, block.timestamp);
    }

    /**
     * @notice Verifies whether a given SHA-256 hash matches the on-chain stored document hash.
     * @param recordId The record ID to check.
     * @param expectedHash The SHA-256 hash to test against on-chain record.
     * @return True if hashes match exactly, false otherwise.
     */
    function verifyDocumentHash(
        string calldata recordId,
        bytes32 expectedHash
    ) external view returns (bool) {
        if (!_recordExists[recordId]) revert RecordNotFound(recordId);
        return _records[recordId].documentHash == expectedHash;
    }

    /**
     * @notice Retrieves full verification record details by record ID.
     */
    function getKYC(string calldata recordId) external view returns (KYCRecord memory) {
        if (!_recordExists[recordId]) revert RecordNotFound(recordId);
        return _records[recordId];
    }

    /**
     * @notice Checks if a record exists.
     */
    function recordExists(string calldata recordId) external view returns (bool) {
        return _recordExists[recordId];
    }

    /**
     * @notice Returns all record IDs associated with a specific identity owner address.
     */
    function getRecordsByOwner(address owner) external view returns (string[] memory) {
        return _ownerRecords[owner];
    }
}
