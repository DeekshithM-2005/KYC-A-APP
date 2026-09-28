import { ethers, network } from "hardhat";
import * as fs from "fs";
import * as path from "path";

async function main() {
  const [deployer] = await ethers.getSigners();
  console.log("==================================================");
  console.log("Deploying BlockID Smart Contracts");
  console.log(`Network:  ${network.name} (Chain ID: ${network.config.chainId})`);
  console.log(`Deployer: ${deployer.address}`);
  console.log("==================================================");

  // 1. Deploy KYCRegistry
  console.log("\n[1/3] Deploying KYCRegistry...");
  const KYCRegistryFactory = await ethers.getContractFactory("KYCRegistry");
  const kycRegistry = await KYCRegistryFactory.deploy(deployer.address);
  await kycRegistry.waitForDeployment();
  const kycRegistryAddress = await kycRegistry.getAddress();
  const kycRegistryTx = kycRegistry.deploymentTransaction()?.hash;
  console.log(`KYCRegistry deployed to: ${kycRegistryAddress}`);
  console.log(`Tx Hash: ${kycRegistryTx}`);

  // 2. Deploy KYCAccessControl
  console.log("\n[2/3] Deploying KYCAccessControl...");
  const KYCAccessControlFactory = await ethers.getContractFactory("KYCAccessControl");
  const accessControl = await KYCAccessControlFactory.deploy();
  await accessControl.waitForDeployment();
  const accessControlAddress = await accessControl.getAddress();
  const accessControlTx = accessControl.deploymentTransaction()?.hash;
  console.log(`KYCAccessControl deployed to: ${accessControlAddress}`);
  console.log(`Tx Hash: ${accessControlTx}`);

  // 3. Deploy AuditTrail
  console.log("\n[3/3] Deploying AuditTrail...");
  const AuditTrailFactory = await ethers.getContractFactory("AuditTrail");
  const auditTrail = await AuditTrailFactory.deploy(deployer.address);
  await auditTrail.waitForDeployment();
  const auditTrailAddress = await auditTrail.getAddress();
  const auditTrailTx = auditTrail.deploymentTransaction()?.hash;
  console.log(`AuditTrail deployed to: ${auditTrailAddress}`);
  console.log(`Tx Hash: ${auditTrailTx}`);

  // Save deployment info
  const deploymentInfo = {
    network: network.name,
    chainId: network.config.chainId,
    deployedAt: new Date().toISOString(),
    deployer: deployer.address,
    contracts: {
      KYCRegistry: {
        address: kycRegistryAddress,
        txHash: kycRegistryTx,
      },
      KYCAccessControl: {
        address: accessControlAddress,
        txHash: accessControlTx,
      },
      AuditTrail: {
        address: auditTrailAddress,
        txHash: auditTrailTx,
      },
    },
  };

  const outputDir = path.join(__dirname, "../deployments");
  if (!fs.existsSync(outputDir)) {
    fs.mkdirSync(outputDir, { recursive: true });
  }

  const outputPath = path.join(outputDir, `deployment-${network.name}.json`);
  fs.writeFileSync(outputPath, JSON.stringify(deploymentInfo, null, 2));
  console.log(`\nDeployment details saved to: ${outputPath}`);
  console.log("==================================================");
}

main().catch((error) => {
  console.error("Deployment failed:", error);
  process.exitCode = 1;
});
