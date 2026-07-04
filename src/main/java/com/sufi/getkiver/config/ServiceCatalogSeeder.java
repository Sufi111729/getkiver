package com.sufi.getkiver.config;

import com.sufi.getkiver.entity.ServiceSubType;
import com.sufi.getkiver.entity.ServiceType;
import com.sufi.getkiver.repository.ServiceSubTypeRepository;
import com.sufi.getkiver.repository.ServiceTypeRepository;
import com.sufi.getkiver.service.ServiceCatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ServiceCatalogSeeder implements CommandLineRunner {

	private final ServiceTypeRepository serviceTypeRepository;
	private final ServiceSubTypeRepository serviceSubTypeRepository;

	@Override
	@Transactional
	public void run(String... args) {
		int order = 1;
		for (CatalogItem item : catalog()) {
			String typeSlug = ServiceCatalogService.slug(item.name());
			ServiceType serviceType = serviceTypeRepository.findBySlug(typeSlug)
					.orElseGet(() -> serviceTypeRepository.save(ServiceType.builder()
							.name(item.name())
							.slug(typeSlug)
							.icon(item.icon())
							.displayOrder(orderValue(item.name()))
							.active(true)
							.build()));
			serviceType.setName(item.name());
			serviceType.setIcon(item.icon());
			serviceType.setDisplayOrder(order++);

			int subOrder = 1;
			for (String subTypeName : item.subTypes()) {
				String subSlug = ServiceCatalogService.slug(subTypeName);
				ServiceSubType subType = serviceSubTypeRepository.findByServiceTypeIdAndSlug(serviceType.getId(), subSlug)
						.orElseGet(() -> serviceSubTypeRepository.save(ServiceSubType.builder()
								.serviceType(serviceType)
								.name(subTypeName)
								.slug(subSlug)
								.displayOrder(orderValue(subTypeName))
								.active(true)
								.build()));
				subType.setServiceType(serviceType);
				subType.setName(subTypeName);
				subType.setDisplayOrder(subOrder++);
			}
		}
	}

	private int orderValue(String ignored) {
		return 0;
	}

	private List<CatalogItem> catalog() {
		return List.of(
				item("Electrician", "bolt", "House Wiring", "New Wiring Installation", "Electrical Fault Repair", "Fan Repair", "Ceiling Fan Installation", "Exhaust Fan Installation", "Switchboard Repair", "Socket Repair", "Plug Point Repair", "MCB Installation", "MCB Repair", "DB Box Installation", "Meter Board Work", "Inverter Installation", "Inverter Repair", "UPS Installation", "Stabilizer Repair", "Geyser Electrical Repair", "Light Installation", "LED Light Repair", "Tube Light Repair", "Chandelier Installation", "Doorbell Repair", "Earthing Work", "Electrical Panel Repair", "Power Backup Setup", "Commercial Electrical Work", "Industrial Electrical Work", "Other"),
				item("Plumber", "droplet", "Tap Repair", "Tap Installation", "Pipe Leakage Repair", "Water Pipe Installation", "Drain Pipe Repair", "Drain Cleaning", "Bathroom Fitting", "Toilet Repair", "Flush Tank Repair", "Wash Basin Installation", "Sink Installation", "Kitchen Plumbing", "Water Tank Cleaning", "Water Tank Installation", "Water Motor Repair", "Water Pump Installation", "Shower Installation", "Geyser Pipe Connection", "Sewer Line Repair", "Blocked Drain Repair", "Borewell Pipe Work", "Commercial Plumbing", "Other"),
				item("AC Repair and Service", "snowflake", "AC General Service", "AC Deep Cleaning", "AC Installation", "AC Uninstallation", "AC Gas Refill", "AC Gas Leakage Repair", "AC Cooling Issue Repair", "AC PCB Repair", "AC Compressor Repair", "AC Fan Motor Repair", "AC Water Leakage Repair", "AC Noise Issue Repair", "Window AC Repair", "Split AC Repair", "Inverter AC Repair", "Central AC Service", "Commercial AC Repair", "Other"),
				item("Refrigerator Repair", "box", "Refrigerator Cooling Issue", "Refrigerator Gas Refill", "Compressor Repair", "Thermostat Repair", "Door Seal Repair", "Water Leakage Repair", "Fridge Light Repair", "Deep Freezer Repair", "Single Door Fridge Repair", "Double Door Fridge Repair", "Side-by-Side Fridge Repair", "Commercial Refrigerator Repair", "Other"),
				item("Washing Machine Repair", "rotate-cw", "Washing Machine Service", "Washing Machine Not Starting", "Spin Issue Repair", "Drain Issue Repair", "Water Leakage Repair", "Motor Repair", "PCB Repair", "Drum Repair", "Door Lock Repair", "Top Load Washing Machine Repair", "Front Load Washing Machine Repair", "Semi-Automatic Machine Repair", "Fully Automatic Machine Repair", "Other"),
				item("RO Water Purifier Service", "filter", "RO Installation", "RO Uninstallation", "RO General Service", "Filter Replacement", "Membrane Replacement", "RO Water Leakage Repair", "RO Motor Repair", "RO Pump Repair", "RO PCB Repair", "TDS Adjustment", "Water Purifier Cleaning", "UV Chamber Repair", "UF Filter Replacement", "Commercial RO Service", "Other"),
				item("Geyser Repair", "thermometer", "Geyser Installation", "Geyser Repair", "Geyser Not Heating", "Heating Element Replacement", "Thermostat Repair", "Water Leakage Repair", "Geyser Pipe Connection", "Electric Geyser Repair", "Gas Geyser Repair", "Instant Geyser Repair", "Storage Geyser Repair", "Other"),
				item("Microwave and Oven Repair", "flame", "Microwave Not Heating", "Microwave Plate Issue", "Microwave Door Repair", "Microwave PCB Repair", "Microwave Display Repair", "OTG Repair", "Oven Repair", "Convection Microwave Repair", "Commercial Oven Repair", "Other"),
				item("TV Repair", "tv", "LED TV Repair", "LCD TV Repair", "Smart TV Repair", "TV Display Issue", "TV Screen Issue", "TV No Power Issue", "TV Sound Issue", "TV Remote Issue", "TV Motherboard Repair", "TV Wall Mount Installation", "TV Signal Issue", "Other"),
				item("Computer and Laptop Repair", "laptop", "Laptop Repair", "Desktop Repair", "Laptop Screen Replacement", "Laptop Keyboard Repair", "Laptop Battery Replacement", "Laptop Charger Repair", "Laptop Motherboard Repair", "Laptop Heating Issue", "Laptop Software Installation", "Windows Installation", "Data Recovery", "Virus Removal", "RAM Upgrade", "SSD Upgrade", "Hard Disk Repair", "Printer Setup", "Networking Setup", "Other"),
				item("Mobile Repair", "smartphone", "Mobile Screen Replacement", "Mobile Battery Replacement", "Charging Port Repair", "Mobile Speaker Repair", "Mobile Mic Repair", "Mobile Camera Repair", "Mobile Software Issue", "Mobile Water Damage Repair", "Mobile Motherboard Repair", "Mobile Network Issue", "Mobile Back Panel Replacement", "Tablet Repair", "Other"),
				item("CCTV and Security System", "camera", "CCTV Installation", "CCTV Camera Repair", "CCTV DVR Repair", "CCTV NVR Repair", "CCTV Wiring", "CCTV Remote Viewing Setup", "IP Camera Installation", "Biometric Attendance Installation", "Access Control Installation", "Video Doorbell Installation", "Intercom Installation", "Security Alarm Installation", "Other"),
				item("Carpenter", "hammer", "Furniture Repair", "Furniture Assembly", "Bed Repair", "Sofa Repair", "Chair Repair", "Table Repair", "Door Repair", "Door Installation", "Window Repair", "Modular Kitchen Repair", "Wardrobe Repair", "Wooden Partition Work", "Wooden Shelf Installation", "Cabinet Repair", "Custom Furniture Work", "Other"),
				item("Painter", "paintbrush", "Interior Painting", "Exterior Painting", "Wall Putty Work", "Wall Texture Work", "Wallpaper Installation", "Wallpaper Removal", "Waterproof Painting", "Metal Painting", "Wood Painting", "Spray Painting", "Enamel Painting", "Commercial Painting", "Other"),
				item("Mason and Civil Work", "brick-wall", "Brick Work", "Cement Work", "Plaster Work", "Tile Work", "Marble Work", "Floor Repair", "Bathroom Renovation", "Kitchen Renovation", "Wall Repair", "Ceiling Repair", "Waterproofing", "Concrete Work", "Small Construction Work", "Demolition Work", "Other"),
				item("Tile and Marble Work", "grid", "Floor Tile Installation", "Wall Tile Installation", "Bathroom Tile Work", "Kitchen Tile Work", "Tile Repair", "Tile Replacement", "Marble Installation", "Granite Installation", "Floor Polishing", "Tile Grouting", "Other"),
				item("Welder and Fabricator", "wrench", "Iron Gate Repair", "Iron Gate Installation", "Window Grill Work", "Stair Railing Work", "Balcony Railing Work", "Steel Furniture Work", "Metal Door Work", "Shed Installation", "Welding Repair", "Aluminum Fabrication", "Stainless Steel Fabrication", "Other"),
				item("Pest Control", "shield", "Cockroach Control", "Termite Control", "Bed Bug Control", "Mosquito Control", "Rat Control", "Ant Control", "Lizard Control", "Bee Removal", "General Pest Control", "Commercial Pest Control", "Other"),
				item("House Cleaning", "sparkles", "Home Deep Cleaning", "Bathroom Cleaning", "Kitchen Cleaning", "Sofa Cleaning", "Carpet Cleaning", "Mattress Cleaning", "Water Tank Cleaning", "Office Cleaning", "Move-In Cleaning", "Move-Out Cleaning", "Post Construction Cleaning", "Other"),
				item("Appliance Repair", "plug", "Mixer Grinder Repair", "Induction Repair", "Chimney Repair", "Hob Repair", "Gas Stove Repair", "Dishwasher Repair", "Vacuum Cleaner Repair", "Air Cooler Repair", "Room Heater Repair", "Iron Repair", "Toaster Repair", "Other"),
				item("Gas Stove and Chimney Service", "flame-kindling", "Gas Stove Repair", "Gas Stove Installation", "Gas Pipeline Check", "Gas Leakage Check", "Chimney Cleaning", "Chimney Repair", "Chimney Installation", "Chimney Motor Repair", "Hob Repair", "Kitchen Exhaust Repair", "Other"),
				item("Solar Panel Service", "sun", "Solar Panel Installation", "Solar Panel Cleaning", "Solar Inverter Installation", "Solar Inverter Repair", "Solar Battery Replacement", "Solar Wiring Work", "Solar Panel Repair", "Rooftop Solar Service", "Other"),
				item("Generator and Inverter Service", "battery-charging", "Generator Repair", "Generator Service", "Generator Installation", "Inverter Repair", "Inverter Battery Replacement", "Inverter Installation", "UPS Repair", "Power Backup Service", "Other"),
				item("Internet and Wi-Fi Technician", "wifi", "Wi-Fi Router Setup", "Wi-Fi Router Repair", "Broadband Setup", "LAN Cable Installation", "Network Cable Repair", "Fiber Cable Setup", "CCTV Network Setup", "Office Network Setup", "Wi-Fi Range Extender Setup", "Other"),
				item("Web Developer and IT Services", "code", "Website Development", "E-commerce Website Development", "Portfolio Website Development", "Business Website Development", "Web Application Development", "Frontend Development", "Backend Development", "Full Stack Development", "API Development", "Database Design", "Website Bug Fixing", "Website Maintenance", "Domain Setup", "Hosting Setup", "SEO Setup", "WordPress Development", "Other"),
				item("Photographer and Video Services", "camera", "Wedding Photography", "Event Photography", "Birthday Photography", "Product Photography", "Portrait Photography", "Passport Photo Service", "Video Shooting", "Video Editing", "Drone Photography", "Other"),
				item("Driver Services", "car", "Car Driver", "Taxi Driver", "Personal Driver", "Delivery Driver", "Commercial Driver", "Outstation Driver", "Temporary Driver", "Other"),
				item("Movers and Packers", "truck", "House Shifting", "Office Shifting", "Local Moving", "Intercity Moving", "Packing Service", "Loading Service", "Unloading Service", "Furniture Moving", "Other"),
				item("Tuition and Home Tutor", "book-open", "School Tuition", "Maths Tutor", "Science Tutor", "English Tutor", "Computer Tutor", "Coding Tutor", "Home Tutor", "Online Tutor", "Competitive Exam Tutor", "Other"),
				item("Beauty and Salon at Home", "scissors", "Haircut", "Hair Styling", "Makeup Service", "Bridal Makeup", "Facial", "Manicure", "Pedicure", "Mehndi", "Spa Service", "Other"),
				item("Other Local Service", "circle", "Other")
		);
	}

	private CatalogItem item(String name, String icon, String... subTypes) {
		return new CatalogItem(name, icon, List.of(subTypes));
	}

	private record CatalogItem(String name, String icon, List<String> subTypes) {
	}
}
