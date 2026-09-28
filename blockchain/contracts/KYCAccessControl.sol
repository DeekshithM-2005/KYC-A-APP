// SPDX-License-Identifier: MIT
pragma solidity ^0.8.24;

/**
 * @title KYCAccessControl
 * @notice Manages institutional access permissions for user-held KYC records.
 * @dev Only the identity owner can approve, deny, or revoke access to their identity records.
 */
contract KYCAccessControl {

    enum PermissionStatus {
        PENDING,
        GRANTED,
        DENIED,
        REVOKED,
        EXPIRED
    }

    struct Permission {
        bytes32 permissionId;
        address owner;
        address requester;
        string recordId;
        string purpose;
        uint256 createdAt;
        uint256 expiresAt;
        PermissionStatus status;
    }

    // Mapping: permissionId => Permission
    mapping(bytes32 => Permission) private _permissions;

    // Mapping: owner => list of permissionIds
    mapping(address => bytes32[]) private _ownerPermissions;

    // Mapping: requester => list of permissionIds
    mapping(address => bytes32[]) private _requesterPermissions;

    // Mapping: (requester, recordId) => active permissionId
    mapping(address => mapping(string => bytes32)) private _activePermissions;

    // Total permissions counter
    uint256 public totalPermissionsCount;

    // --- Events ---
    event AccessRequested(
        bytes32 indexed permissionId,
        address indexed owner,
        address indexed requester,
        string recordId,
        string purpose,
        uint256 createdAt
    );

    event AccessApproved(
        bytes32 indexed permissionId,
        address indexed owner,
        address indexed requester,
        uint256 expiresAt
    );

    event AccessDenied(
        bytes32 indexed permissionId,
        address indexed owner,
        address indexed requester,
        string reason
    );

    event AccessRevoked(
        bytes32 indexed permissionId,
        address indexed owner,
        address indexed requester,
        string reason
    );

    // --- Custom Errors ---
    error PermissionNotFound(bytes32 permissionId);
    error UnauthorizedOwner(address caller);
    error InvalidPermissionState(PermissionStatus current);
    error InvalidParameters();
    error ActivePermissionExists(bytes32 existingPermissionId);

    /**
     * @notice Institutions or verifiers call this to request access to a user's verified KYC record.
     * @param owner The identity owner address.
     * @param recordId The target KYC record ID.
     * @param purpose Reason for requesting access (e.g., "Account Opening").
     * @param durationSeconds Duration of validity once approved.
     * @return permissionId Unique identifier for this permission request.
     */
    function requestAccess(
        address owner,
        string calldata recordId,
        string calldata purpose,
        uint256 durationSeconds
    ) external returns (bytes32 permissionId) {
        if (owner == address(0) || owner == msg.sender) revert InvalidParameters();
        if (bytes(recordId).length == 0 || durationSeconds == 0) revert InvalidParameters();

        // Check if there is already a granted, non-expired permission
        bytes32 existingId = _activePermissions[msg.sender][recordId];
        if (existingId != bytes32(0)) {
            Permission storage existing = _permissions[existingId];
            if (existing.status == PermissionStatus.GRANTED && block.timestamp < existing.expiresAt) {
                revert ActivePermissionExists(existingId);
            }
        }

        permissionId = keccak256(
            abi.encodePacked(
                owner,
                msg.sender,
                recordId,
                block.timestamp,
                totalPermissionsCount
            )
        );

        Permission memory newPerm = Permission({
            permissionId: permissionId,
            owner: owner,
            requester: msg.sender,
            recordId: recordId,
            purpose: purpose,
            createdAt: block.timestamp,
            expiresAt: block.timestamp + durationSeconds,
            status: PermissionStatus.PENDING
        });

        _permissions[permissionId] = newPerm;
        _ownerPermissions[owner].push(permissionId);
        _requesterPermissions[msg.sender].push(permissionId);
        _activePermissions[msg.sender][recordId] = permissionId;
        totalPermissionsCount++;

        emit AccessRequested(
            permissionId,
            owner,
            msg.sender,
            recordId,
            purpose,
            block.timestamp
        );
    }

    /**
     * @notice Identity owner approves a pending access request.
     */
    function approveAccess(bytes32 permissionId) external {
        Permission storage perm = _permissions[permissionId];
        if (perm.permissionId == bytes32(0)) revert PermissionNotFound(permissionId);
        if (perm.owner != msg.sender) revert UnauthorizedOwner(msg.sender);
        if (perm.status != PermissionStatus.PENDING) revert InvalidPermissionState(perm.status);

        perm.status = PermissionStatus.GRANTED;

        emit AccessApproved(
            permissionId,
            perm.owner,
            perm.requester,
            perm.expiresAt
        );
    }

    /**
     * @notice Identity owner denies a pending access request.
     */
    function denyAccess(bytes32 permissionId, string calldata reason) external {
        Permission storage perm = _permissions[permissionId];
        if (perm.permissionId == bytes32(0)) revert PermissionNotFound(permissionId);
        if (perm.owner != msg.sender) revert UnauthorizedOwner(msg.sender);
        if (perm.status != PermissionStatus.PENDING) revert InvalidPermissionState(perm.status);

        perm.status = PermissionStatus.DENIED;

        emit AccessDenied(permissionId, perm.owner, perm.requester, reason);
    }

    /**
     * @notice Identity owner revokes a previously granted access permission.
     */
    function revokeAccess(bytes32 permissionId, string calldata reason) external {
        Permission storage perm = _permissions[permissionId];
        if (perm.permissionId == bytes32(0)) revert PermissionNotFound(permissionId);
        if (perm.owner != msg.sender) revert UnauthorizedOwner(msg.sender);
        if (perm.status != PermissionStatus.GRANTED) revert InvalidPermissionState(perm.status);

        perm.status = PermissionStatus.REVOKED;

        emit AccessRevoked(permissionId, perm.owner, perm.requester, reason);
    }

    /**
     * @notice Verifies if a requester currently has active, valid access to an identity record.
     */
    function hasAccess(
        address requester,
        string calldata recordId
    ) external view returns (bool) {
        bytes32 permId = _activePermissions[requester][recordId];
        if (permId == bytes32(0)) return false;

        Permission storage perm = _permissions[permId];
        if (perm.status != PermissionStatus.GRANTED) return false;
        if (block.timestamp > perm.expiresAt) return false;

        return true;
    }

    /**
     * @notice Retrieves full permission metadata by permission ID.
     */
    function getPermission(bytes32 permissionId) external view returns (Permission memory) {
        Permission memory perm = _permissions[permissionId];
        if (perm.permissionId == bytes32(0)) revert PermissionNotFound(permissionId);

        // Dynamically compute EXPIRED state if past expiresAt
        if (perm.status == PermissionStatus.GRANTED && block.timestamp > perm.expiresAt) {
            perm.status = PermissionStatus.EXPIRED;
        }

        return perm;
    }

    /**
     * @notice Retrieves all permission request IDs for an identity owner.
     */
    function getPermissionsByOwner(address owner) external view returns (bytes32[] memory) {
        return _ownerPermissions[owner];
    }

    /**
     * @notice Retrieves all permission request IDs created by a requester.
     */
    function getPermissionsByRequester(address requester) external view returns (bytes32[] memory) {
        return _requesterPermissions[requester];
    }
}
