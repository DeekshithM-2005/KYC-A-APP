import { expect } from "chai";
import { ethers } from "hardhat";
import { AuditTrail } from "../typechain-types";
import { SignerWithAddress } from "@nomicfoundation/hardhat-ethers/signers";

describe("AuditTrail", function () {
  let auditTrail: AuditTrail;
  let admin: SignerWithAddress;
  let user: SignerWithAddress;

  const sampleRecordId = "submission-uuid-001";

  beforeEach(async function () {
    [admin, user] = await ethers.getSigners();

    const Factory = await ethers.getContractFactory("AuditTrail");
    auditTrail = await Factory.deploy(admin.address);
    await auditTrail.waitForDeployment();
  });

  it("should record an audit event and emit AuditEventRecorded", async function () {
    await expect(
      auditTrail.connect(user).recordAuditEvent(sampleRecordId, "KYC_REGISTERED", "tx-ref-12345")
    )
      .to.emit(auditTrail, "AuditEventRecorded")
      .withArgs(0, user.address, sampleRecordId, "KYC_REGISTERED", (val: any) => val > 0);

    expect(await auditTrail.getTotalEventCount()).to.equal(1);

    const event = await auditTrail.getAuditEvent(0);
    expect(event.eventId).to.equal(0);
    expect(event.actor).to.equal(user.address);
    expect(event.recordId).to.equal(sampleRecordId);
    expect(event.eventType).to.equal("KYC_REGISTERED");
    expect(event.txReference).to.equal("tx-ref-12345");
  });

  it("should query audit events by recordId", async function () {
    await auditTrail.connect(user).recordAuditEvent(sampleRecordId, "KYC_REGISTERED", "");
    await auditTrail.connect(user).recordAuditEvent(sampleRecordId, "ACCESS_REQUESTED", "");
    await auditTrail.connect(user).recordAuditEvent("other-record-id", "KYC_REGISTERED", "");

    const eventsForRecord = await auditTrail.getAuditEventsByRecord(sampleRecordId);
    expect(eventsForRecord.length).to.equal(2);
    expect(eventsForRecord[0].eventType).to.equal("KYC_REGISTERED");
    expect(eventsForRecord[1].eventType).to.equal("ACCESS_REQUESTED");
  });

  it("should reject recording an audit event with empty eventType", async function () {
    await expect(
      auditTrail.connect(user).recordAuditEvent(sampleRecordId, "", "ref")
    ).to.be.revertedWithCustomError(auditTrail, "EmptyEventType");
  });

  it("should reject querying out of bounds event ID", async function () {
    await expect(auditTrail.getAuditEvent(99)).to.be.revertedWithCustomError(
      auditTrail,
      "EventNotFound"
    );
  });
});
