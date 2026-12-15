#include <iostream>
#include <fstream>
#include <vector>
#include <ctime>
using namespace std;

class Vehicle {
public:
    int id;
    string name;
    float price;
    bool rented;
    time_t returnTime;

    Vehicle(int i, string n, float p) {
        id = i;
        name = n;
        price = p;
        rented = false;
        returnTime = 0;
    }
};

vector<Vehicle> v = {
    Vehicle(1, "Bike", 50),
    Vehicle(2, "Car", 200),
    Vehicle(3, "Scooter", 40)
};

int main() {
    ifstream in("request.txt");
    ofstream out("response.txt");

    int id, hours;
    in >> id >> hours;

    bool found = false;

    for (auto &veh : v) {
        if (veh.id == id) {
            found = true;

            if (veh.rented) {
                out << "Vehicle already rented!\n";
            } else {
                veh.rented = true;
                time_t now = time(0);
                veh.returnTime = now + (hours * 3600);

                float total = hours * veh.price;

                out << "BOOKING SUCCESS\n";
                out << "Vehicle ID: " << veh.id << "\n";
                out << "Name: " << veh.name << "\n";
                out << "Hours: " << hours << "\n";
                out << "Total Price: " << total << "\n";
                out << "Return Time: " << ctime(&veh.returnTime);
            }
        }
    }

    if (!found) {
        out << "Vehicle not found!\n";
    }

    // Show rented vehicles
    out << "\n--- RENTED VEHICLES ---\n";
    for (auto &veh : v) {
        if (veh.rented) {
            out << "ID: " << veh.id 
                << " Free at: " 
                << ctime(&veh.returnTime);
        }
    }

    in.close();
    out.close();
}