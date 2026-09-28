import { expect } from "chai";
import { ethers } from "hardhat";
import { KYCRegistry } from "../typechain-types";
import { SignerWithAddress } from "@nomicfoundation/hardhat-ethers/signers";

describe("KYCRegistry", function () {
  let kycRegistry: KYCRegistry;
  let admin: SignerWithAddress;
  let verifier: SignerWithAddress;
  let user1: SignerWithAddress;
  let user2: SignerWithAddress;

  const sampleRecordId = "submission-uuid-001";
  const sampleHash = ethers.keccak256(ethers.toUtf8Bytes("canonical-sha256-hash-sample"));
  const sampleCid = "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco";

  beforeEach(async function () {
    [admin, verifier, user1, user2] = await ethers.getSigners();

    const KYCRegistryFactory = await ethers.getContractFactory("KYCRegistry");
    kycRegistry = await KYCRegistryFactory.deploy(admin.address);
    await kycRegistry.waitForDeployment();

    // Grant verifier role to verifier account
    const verifierRole = await kycRegistry.VERIFIER_ROLE();
    await kycRegistry.connect(admin).grantRole(verifierRole, verifier.address);
  });

  describe("Registration", function () {
    it("should register a KYC record successfully with initial PROCESSING status", async function () {
      await expect(
        kycRegistry.connect(user1).registerKYC(sampleRecordId, sampleHash, sampleCid)
      )
        .to.emit(kycRegistry, "KYCRegistered")
        .withArgs(sampleRecordId, user1.address, sampleHash, sampleCid, (val: any) => val > 0);

      const record = await kycRegistry.getKYC(sampleRecordId);
      expect(record.recordId).to.equal(sampleRecordId);
      expect(record.owner).to.equal(user1.address);
      expect(record.documentHash).to.equal(sampleHash);
      expect(record.ipfsCid).to.equal(sampleCid);
      expect(record.status).to.equal(1); // KYCStatus.PROCESSING
      expect(record.version).to.equal(1);
    });

    it("should reject duplicate registration of the same recordId", async function () {
      await kycRegistry.connect(user1).registerKYC(sampleRecordId, sampleHash, sampleCid);

      await expect(
        kycRegistry.connect(user2).registerKYC(sampleRecordId, sampleHash, sampleCid)
      ).to.be.revertedWithCustomError(kycRegistry, "AlreadyRegistered");
    });

    it("should reject empty recordId", async function () {
      await expect(
        kycRegistry.connect(user1).registerKYC("", sampleHash, sampleCid)
      ).to.be.revertedWithCustomError(kycRegistry, "EmptyRecordId");
    });

    it("should reject zero document hash", async function () {
      await expect(
        kycRegistry.connect(user1).registerKYC(sampleRecordId, ethers.ZeroHash, sampleCid)
      ).to.be.revertedWithCustomError(kycRegistry, "InvalidHash");
    });

    it("should reject empty IPFS CID", async function () {
      await expect(
        kycRegistry.connect(user1).registerKYC(sampleRecordId, sampleHash, "")
      ).to.be.revertedWithCustomError(kycRegistry, "InvalidCID");
    });
  });

  describe("Status Updates & Roles", function () {
    beforeEach(async function () {
      await kycRegistry.connect(user1).registerKYC(sampleRecordId, sampleHash, sampleCid);
    });

    it("should allow an authorized verifier to mark KYC as VERIFIED", async function () {
      await expect(
        kycRegistry.connect(verifier).updateKYCStatus(sampleRecordId, 3, "Verified by Compliance Officer") // 3 = VERIFIED
      )
        .to.emit(kycRegistry, "KYCStatusUpdated")
        .withArgs(sampleRecordId, 1, 3, verifier.address, "Verified by Compliance Officer", (val: any) => val > 0);

      const record = await kycRegistry.getKYC(sampleRecordId);
      expect(record.status).to.equal(3); // VERIFIED
      expect(record.version).to.equal(2);
    });

    it("should reject status update by unauthorized user", async function () {
      await expect(
        kycRegistry.connect(user1).updateKYCStatus(sampleRecordId, 3, "Self-verification")
      ).to.be.revertedWithCustomError(kycRegistry, "AccessControlUnauthorizedAccount");
    });

    it("should allow record owner to revoke their submission", async function () {
      await expect(
        kycRegistry.connect(user1).revokeKYC(sampleRecordId, "User requested revocation")
      )
        .to.emit(kycRegistry, "KYCRevoked")
        .withArgs(sampleRecordId, user1.address, "User requested revocation", (val: any) => val > 0);

      const record = await kycRegistry.getKYC(sampleRecordId);
      expect(record.status).to.equal(5); // REVOKED
    });

    it("should reject revocation by unauthorized third party", async function () {
      await expect(
        kycRegistry.connect(user2).revokeKYC(sampleRecordId, "Malicious revocation attempt")
      ).to.be.revertedWithCustomError(kycRegistry, "UnauthorizedCaller");
    });
  });

  describe("Hash Verification & Queries", function () {
    beforeEach(async function () {
      await kycRegistry.connect(user1).registerKYC(sampleRecordId, sampleHash, sampleCid);
    });

    it("should return true for matching document hash", async function () {
      const isMatch = await kycRegistry.verifyDocumentHash(sampleRecordId, sampleHash);
      expect(isMatch).to.be.true;
    });

    it("should return false for different document hash", async function () {
      const differentHash = ethers.keccak256(ethers.toUtf8Bytes("tampered-content"));
      const isMatch = await kycRegistry.verifyDocumentHash(sampleRecordId, differentHash);
      expect(isMatch).to.be.false;
    });

    it("should list records for owner address", async function () {
      const ownerRecords = await kycRegistry.getRecordsByOwner(user1.address);
      expect(ownerRecords.length).to.equal(1);
      expect(ownerRecords[0]).to.equal(sampleRecordId);
    });
  });
});
