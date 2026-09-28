import { expect } from "chai";
import { ethers } from "hardhat";
import { KYCAccessControl } from "../typechain-types";
import { SignerWithAddress } from "@nomicfoundation/hardhat-ethers/signers";
import { time } from "@nomicfoundation/hardhat-network-helpers";

describe("KYCAccessControl", function () {
  let accessControl: KYCAccessControl;
  let owner: SignerWithAddress;
  let institution: SignerWithAddress;
  let unauthorizedUser: SignerWithAddress;

  const sampleRecordId = "submission-uuid-001";
  const duration = 86400; // 24 hours in seconds

  beforeEach(async function () {
    [owner, institution, unauthorizedUser] = await ethers.getSigners();

    const Factory = await ethers.getContractFactory("KYCAccessControl");
    accessControl = await Factory.deploy();
    await accessControl.waitForDeployment();
  });

  describe("Access Request & Approval", function () {
    it("should allow an institution to request access", async function () {
      const tx = await accessControl
        .connect(institution)
        .requestAccess(owner.address, sampleRecordId, "Mortgage Verification", duration);

      await expect(tx)
        .to.emit(accessControl, "AccessRequested")
        .withArgs((val: any) => typeof val === "string", owner.address, institution.address, sampleRecordId, "Mortgage Verification", (val: any) => val > 0);

      const ownerPerms = await accessControl.getPermissionsByOwner(owner.address);
      expect(ownerPerms.length).to.equal(1);

      const perm = await accessControl.getPermission(ownerPerms[0]);
      expect(perm.status).to.equal(0); // PENDING
      expect(perm.owner).to.equal(owner.address);
      expect(perm.requester).to.equal(institution.address);
    });

    it("should allow the identity owner to approve access", async function () {
      await accessControl
        .connect(institution)
        .requestAccess(owner.address, sampleRecordId, "Bank Onboarding", duration);

      const ownerPerms = await accessControl.getPermissionsByOwner(owner.address);
      const permId = ownerPerms[0];

      await expect(accessControl.connect(owner).approveAccess(permId))
        .to.emit(accessControl, "AccessApproved")
        .withArgs(permId, owner.address, institution.address, (val: any) => val > 0);

      const perm = await accessControl.getPermission(permId);
      expect(perm.status).to.equal(1); // GRANTED

      const hasActiveAccess = await accessControl.hasAccess(institution.address, sampleRecordId);
      expect(hasActiveAccess).to.be.true;
    });

    it("should reject approval by unauthorized user", async function () {
      await accessControl
        .connect(institution)
        .requestAccess(owner.address, sampleRecordId, "Verification", duration);

      const ownerPerms = await accessControl.getPermissionsByOwner(owner.address);
      const permId = ownerPerms[0];

      await expect(
        accessControl.connect(unauthorizedUser).approveAccess(permId)
      ).to.be.revertedWithCustomError(accessControl, "UnauthorizedOwner");
    });
  });

  describe("Access Denial & Revocation", function () {
    let permId: string;

    beforeEach(async function () {
      await accessControl
        .connect(institution)
        .requestAccess(owner.address, sampleRecordId, "Loan Verification", duration);

      const ownerPerms = await accessControl.getPermissionsByOwner(owner.address);
      permId = ownerPerms[0];
    });

    it("should allow identity owner to deny pending request", async function () {
      await expect(accessControl.connect(owner).denyAccess(permId, "Unrecognized institution"))
        .to.emit(accessControl, "AccessDenied")
        .withArgs(permId, owner.address, institution.address, "Unrecognized institution");

      const perm = await accessControl.getPermission(permId);
      expect(perm.status).to.equal(2); // DENIED

      const hasActiveAccess = await accessControl.hasAccess(institution.address, sampleRecordId);
      expect(hasActiveAccess).to.be.false;
    });

    it("should allow identity owner to revoke granted access", async function () {
      await accessControl.connect(owner).approveAccess(permId);

      await expect(accessControl.connect(owner).revokeAccess(permId, "Service completed"))
        .to.emit(accessControl, "AccessRevoked")
        .withArgs(permId, owner.address, institution.address, "Service completed");

      const perm = await accessControl.getPermission(permId);
      expect(perm.status).to.equal(3); // REVOKED

      const hasActiveAccess = await accessControl.hasAccess(institution.address, sampleRecordId);
      expect(hasActiveAccess).to.be.false;
    });

    it("should return false for hasAccess when permission expires", async function () {
      await accessControl.connect(owner).approveAccess(permId);
      expect(await accessControl.hasAccess(institution.address, sampleRecordId)).to.be.true;

      // Fast-forward time past expiration
      await time.increase(duration + 10);

      expect(await accessControl.hasAccess(institution.address, sampleRecordId)).to.be.false;
      const perm = await accessControl.getPermission(permId);
      expect(perm.status).to.equal(4); // EXPIRED
    });
  });
});
