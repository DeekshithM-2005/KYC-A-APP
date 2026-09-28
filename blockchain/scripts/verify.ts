import { run, network } from "hardhat";
import * as fs from "fs";
import * as path from "path";

async function main() {
  const deploymentPath = path.join(__dirname, `../deployments/deployment-${network.name}.json`);
  if (!fs.existsSync(deploymentPath)) {
    throw new Error(`No deployment file found for network: ${network.name}`);
  }

  const deployment = JSON.parse(fs.readFileSync(deploymentPath, "utf-8"));
  const deployer = deployment.deployer;

  console.log(`Verifying contracts on ${network.name}...`);

  // 1. Verify KYCRegistry
  try {
    console.log(`Verifying KYCRegistry at ${deployment.contracts.KYCRegistry.address}...`);
    await run("verify:verify", {
      address: deployment.contracts.KYCRegistry.address,
      constructorArguments: [deployer],
    });
    console.log("KYCRegistry verified successfully!");
  } catch (e: any) {
    console.warn("KYCRegistry verification note:", e.message);
  }

  // 2. Verify KYCAccessControl
  try {
    console.log(`Verifying KYCAccessControl at ${deployment.contracts.KYCAccessControl.address}...`);
    await run("verify:verify", {
      address: deployment.contracts.KYCAccessControl.address,
      constructorArguments: [],
    });
    console.log("KYCAccessControl verified successfully!");
  } catch (e: any) {
    console.warn("KYCAccessControl verification note:", e.message);
  }

  // 3. Verify AuditTrail
  try {
    console.log(`Verifying AuditTrail at ${deployment.contracts.AuditTrail.address}...`);
    await run("verify:verify", {
      address: deployment.contracts.AuditTrail.address,
      constructorArguments: [deployer],
    });
    console.log("AuditTrail verified successfully!");
  } catch (e: any) {
    console.warn("AuditTrail verification note:", e.message);
  }
}

main().catch((error) => {
  console.error("Verification failed:", error);
  process.exitCode = 1;
});
